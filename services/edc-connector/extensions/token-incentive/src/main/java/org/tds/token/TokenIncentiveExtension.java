package org.tds.token;

import org.eclipse.edc.connector.controlplane.transfer.spi.observe.TransferProcessObservable;
import org.eclipse.edc.runtime.metamodel.annotation.Extension;
import org.eclipse.edc.spi.system.ServiceExtension;
import org.eclipse.edc.spi.system.ServiceExtensionContext;
import org.tds.core.bcos.BcosClientService;
import org.tds.exchange.ExchangeEventService;
import org.tds.notary.TransferAuditService;
import org.tds.notary.business.BusinessUsageService;
import org.tds.wallet.client.WalletServiceClient;

/**
 * TDS Token 激励扩展 —— FISCO BCOS IncentiveToken + MySQL 台账
 * <p>
 * 职责：
 * <ol>
 *   <li>初始化 {@link TokenRewardService}（链上铸币 + 本地台账双轨）</li>
 *   <li>向 EDC {@link TransferProcessObservable} 注册 {@link TransferRewardListener}，
 *       在传输 COMPLETED 时自动发放 TDST 奖励</li>
 * </ol>
 *
 * 配置项：
 * <ul>
 *   <li>{@code tds.token.enabled}                    — 是否开启 Token 激励（默认 false）</li>
 *   <li>{@code tds.blockchain.contract.token.address} — IncentiveToken 合约地址</li>
 *   <li>{@code tds.token.reward.bytes.per.token}      — 每 TDST 对应的数据字节数（默认 1048576 = 1 MB）</li>
 *   <li>{@code tds.token.reward.default.node.address} — 默认奖励接收节点的链上地址（可被 TransferProcess 属性覆盖）</li>
 *   <li>{@code tds.token.reward.default.node.did}     — 默认奖励节点 DID</li>
 *   <li>{@code tds.audit.db.url / user / pass}        — Token 台账复用审计 DB 连接</li>
 * </ul>
 */
@Extension("TDS Token Incentive Extension")
public class TokenIncentiveExtension implements ServiceExtension {

    private static final String CHAIN_MASTER_ENABLED = "tds.chain.master.enabled";
    private static final String TOKEN_ENABLED           = "tds.token.enabled";
    private static final String TOKEN_CONTRACT_ADDRESS  = "tds.blockchain.contract.token.address";
    private static final String BYTES_PER_TOKEN         = "tds.token.reward.bytes.per.token";
    private static final String DEFAULT_NODE_ADDRESS    = "tds.token.reward.default.node.address";
    private static final String DEFAULT_NODE_DID        = "tds.token.reward.default.node.did";
    private static final String LOCAL_NODE_DID          = "tds.did.local.did";
    private static final String PARTICIPANT_ID          = "edc.participant.id";
    // 台账 DB 复用 audit 配置
    private static final String AUDIT_DB_URL            = "tds.audit.db.url";
    private static final String AUDIT_DB_USER           = "tds.audit.db.user";
    private static final String AUDIT_DB_PASS           = "tds.audit.db.pass";

    @Override
    public String name() {
        return "TDS Blockchain (FISCO BCOS) Token Incentive Extension";
    }

    @Override
    public void initialize(ServiceExtensionContext context) {
        var monitor = context.getMonitor();
        monitor.info("[Token] Initializing TDS Token Incentive (资产清结算) extension...");

        boolean tokenEnabled = context.getSetting(TOKEN_ENABLED, true);
        boolean chainMasterEnabled = context.getSetting(CHAIN_MASTER_ENABLED, false);
        if (!tokenEnabled) {
            monitor.warning("[Token] Token incentive disabled by tds.token.enabled=false.");
            return;
        }

        // 获取 BCOS 客户端
        BcosClientService bcosClientService = null;
        if (context.hasService(BcosClientService.class)) {
            bcosClientService = context.getService(BcosClientService.class);
        }
        if (bcosClientService == null || !bcosClientService.isReady()) {
            monitor.warning("[Token] BcosClientService not ready. Token rewards will be queued locally until chain is up.");
        }
        if (!chainMasterEnabled) {
            monitor.info("[Token] Chain master switch is off. Token rewards will use MySQL token_ledger as the source of truth.");
        }

        String tokenAddress    = context.getSetting(TOKEN_CONTRACT_ADDRESS, "");
        long bytesPerToken     = Long.parseLong(context.getSetting(BYTES_PER_TOKEN, "1048576"));
        String defaultAddress  = context.getSetting(DEFAULT_NODE_ADDRESS, "");
        String defaultDid      = context.getSetting(DEFAULT_NODE_DID, "did:tds:local-node");

        if (tokenAddress.isBlank()) {
            monitor.warning("[Token] IncentiveToken contract address not configured (tds.blockchain.contract.token.address).");
        }

        // 初始化 Token 奖励服务
        var tokenRewardService = new TokenRewardService(monitor, bcosClientService, tokenAddress, bytesPerToken);

        // 初始化台账 DB（复用 audit 数据库连接）
        String dbUrl  = context.getSetting(AUDIT_DB_URL, "jdbc:mysql://127.0.0.1:3306/tds_audit?useSSL=false");
        String dbUser = context.getSetting(AUDIT_DB_USER, "root");
        String dbPass = context.getSetting(AUDIT_DB_PASS, "CHANGE_ME_BEFORE_DEPLOY");
        try {
            tokenRewardService.initLedger(dbUrl, dbUser, dbPass);
        } catch (Exception e) {
            monitor.warning("[Token] Failed to initialize token ledger DB: " + e.getMessage()
                    + " — chain rewards will still work but local ledger will be unavailable.");
        }

        // 注册传输完成监听器
        var observable = context.getService(TransferProcessObservable.class);
        if (observable != null) {
            var transferAuditService = context.hasService(TransferAuditService.class) ? context.getService(TransferAuditService.class) : null;
            var businessUsageService = context.hasService(BusinessUsageService.class) ? context.getService(BusinessUsageService.class) : null;
            var walletServiceClient = context.hasService(WalletServiceClient.class) ? context.getService(WalletServiceClient.class) : null;
            var exchangeEventService = context.hasService(ExchangeEventService.class) ? context.getService(ExchangeEventService.class) : null;
            var listener = new TransferRewardListener(
                    monitor,
                    tokenRewardService,
                    transferAuditService,
                    businessUsageService,
                    walletServiceClient,
                    exchangeEventService,
                    context.getSetting(PARTICIPANT_ID, "tds-local-participant"),
                    context.getSetting(LOCAL_NODE_DID, "did:tds:local-node"),
                    defaultAddress,
                    defaultDid);
            observable.registerListener(listener);
            monitor.info("[Token] TransferRewardListener registered. TDST rewards will be issued on transfer COMPLETED.");
        } else {
            monitor.warning("[Token] TransferProcessObservable not found in EDC context. "
                    + "Ensure control-plane-core is on the classpath.");
        }

        // 注册服务，供前端 API 调用余额查询
        context.registerService(TokenRewardService.class, tokenRewardService);
        monitor.info("[Token] TokenRewardService registered. bytesPerToken=" + bytesPerToken);
    }
}
