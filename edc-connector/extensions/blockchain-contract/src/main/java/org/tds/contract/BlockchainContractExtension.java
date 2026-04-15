package org.tds.contract;

import org.eclipse.edc.connector.controlplane.contract.spi.negotiation.observe.ContractNegotiationObservable;
import org.eclipse.edc.runtime.metamodel.annotation.Extension;
import org.eclipse.edc.spi.system.ServiceExtension;
import org.eclipse.edc.spi.system.ServiceExtensionContext;
import org.tds.core.bcos.BcosClientService;
import org.tds.identity.DidService;
import org.tds.identity.ParticipantIdentityResolver;
import org.tds.identity.client.IdentityServiceClient;

/**
 * TDS 合约存证扩展 —— FISCO BCOS DataContractNotary
 * <p>
 * 职责：
 * <ol>
 *   <li>初始化 {@link DataContractOnChainService}（链上 DataContractNotary 的 Java 封装）</li>
 *   <li>向 EDC {@link ContractNegotiationObservable} 注册 {@link NegotiationAnchorListener}，
 *       拦截 FINALIZED 状态，自动在链上写入合约凭据</li>
 * </ol>
 *
 * 配置项：
 * <ul>
 *   <li>{@code tds.contract.anchor.enabled}     — 是否开启链上存证（默认 false）</li>
 *   <li>{@code tds.blockchain.contract.notary.address} — DataContractNotary 合约地址</li>
 *   <li>{@code tds.did.local.did}               — 本节点 DID（作为 providerDid 写入链上）</li>
 * </ul>
 */
@Extension("TDS Blockchain Contract Anchor Extension")
public class BlockchainContractExtension implements ServiceExtension {

    private static final String CHAIN_MASTER_ENABLED = "tds.chain.master.enabled";
    private static final String ANCHOR_ENABLED        = "tds.contract.anchor.enabled";
    private static final String NOTARY_ADDRESS        = "tds.blockchain.contract.notary.address";
    private static final String LOCAL_NODE_DID        = "tds.did.local.did";
    private static final String PARTICIPANT_ALIASES   = "tds.identity.participant.aliases";
    private static final String STRICT_DID_VALIDATION = "tds.identity.negotiation.strict-did";
    private static final String STRICT_IDENTITY_VALIDATION = "tds.identity.negotiation.strict-identity";
    private static final String IDENTITY_ANCHOR_ON_CHAIN = "tds.identity.issuer.anchor-on-chain";
    @Override
    public String name() {
        return "TDS Blockchain (FISCO BCOS) Smart Contract Anchor Extension";
    }

    @Override
    public void initialize(ServiceExtensionContext context) {
        var monitor = context.getMonitor();
        monitor.info("[ContractAnchor] Initializing blockchain data contract anchor extension...");
        String localDid = context.getSetting(LOCAL_NODE_DID, "did:tds:local-node");

        // 获取 BCOS 客户端
        BcosClientService bcosClientService = null;
        if (context.hasService(BcosClientService.class)) {
            bcosClientService = context.getService(BcosClientService.class);
        }
        if (bcosClientService == null || !bcosClientService.isReady()) {
            monitor.warning("[ContractAnchor] BcosClientService not ready. Chain anchoring will be skipped until connection is established.");
        }

        String notaryAddress = context.getSetting(NOTARY_ADDRESS, "");
        if (notaryAddress.isBlank()) {
            monitor.warning("[ContractAnchor] DataContractNotary address not set (tds.blockchain.contract.notary.address). Anchoring disabled.");
        }

        // 构建链上服务
        var onChainService = new DataContractOnChainService(monitor, bcosClientService, notaryAddress);
        context.registerService(DataContractOnChainService.class, onChainService);
        monitor.info("[ContractAnchor] DataContractOnChainService registered.");

        // 获取 DID 服务（blockchain-identity 模块提供）
        DidService didService = null;
        if (context.hasService(DidService.class)) {
            didService = context.getService(DidService.class);
        }
        IdentityServiceClient identityServiceClient = null;
        if (context.hasService(IdentityServiceClient.class)) {
            identityServiceClient = context.getService(IdentityServiceClient.class);
        }
        var identityResolver = new ParticipantIdentityResolver(
                didService,
                identityServiceClient,
                ParticipantIdentityResolver.parseAliases(context.getSetting(PARTICIPANT_ALIASES, "")),
                context.getSetting(CHAIN_MASTER_ENABLED, false) && context.getSetting(IDENTITY_ANCHOR_ON_CHAIN, false),
                !(context.getSetting(CHAIN_MASTER_ENABLED, false) && context.getSetting(IDENTITY_ANCHOR_ON_CHAIN, false)));

        boolean anchorEnabled = context.getSetting(CHAIN_MASTER_ENABLED, false) && context.getSetting(ANCHOR_ENABLED, true);
        boolean strictDidValidation = context.getSetting(STRICT_DID_VALIDATION, false);
        boolean strictIdentityValidation = context.getSetting(STRICT_IDENTITY_VALIDATION, false);

        // 注册谈判监听器到 EDC Observable
        var observable = context.getService(ContractNegotiationObservable.class);
        if (observable != null) {
            if (anchorEnabled) {
                observable.registerListener(new NegotiationAnchorListener(
                        monitor, onChainService, didService, identityResolver, localDid, strictDidValidation, strictIdentityValidation));
                monitor.info("[ContractAnchor] NegotiationAnchorListener registered. Contracts will be anchored on FINALIZED.");
            } else {
                monitor.warning("[ContractAnchor] Chain anchoring is disabled. Negotiation exchange events will be registered by the audit module when available.");
            }
        } else {
            monitor.warning("[ContractAnchor] ContractNegotiationObservable not found in EDC context. "
                    + "Ensure control-plane-core is on the classpath.");
        }
    }
}
