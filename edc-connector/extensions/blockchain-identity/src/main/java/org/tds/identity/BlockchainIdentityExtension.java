package org.tds.identity;

import org.eclipse.edc.runtime.metamodel.annotation.Extension;
import org.eclipse.edc.spi.system.ServiceExtension;
import org.eclipse.edc.spi.system.ServiceExtensionContext;
import org.tds.core.bcos.BcosClientService;
import org.tds.identity.model.DidDocument;

/**
 * TDS 身份扩展 —— FISCO BCOS DID 注册与验证
 * <p>
 * 启动流程：
 * 1. 从配置读取本节点 DID、公钥、服务端点和 DIDRegistry 合约地址
 * 2. 初始化 {@link FiscoDidService}（链上调用 + 本地 TTL 缓存）
 * 3. 将本节点 DID 文档注册/确认到链上 DIDRegistry 合约
 * 4. 注册 {@link DidService} 到 EDC 服务容器供其他模块（contract、notary、token）使用
 */
@Extension("TDS Blockchain Identity Extension")
public class BlockchainIdentityExtension implements ServiceExtension {

    // --- 配置 key ---
    private static final String CHAIN_MASTER_ENABLED = "tds.chain.master.enabled";
    private static final String DID_ENABLED          = "tds.did.enabled";
    private static final String DID_REGISTRY_ADDRESS = "tds.did.contract.registry.address";
    private static final String LOCAL_NODE_DID        = "tds.did.local.did";
    private static final String LOCAL_NODE_PUBKEY     = "tds.did.local.publicKeyBase64";
    private static final String LOCAL_NODE_ENDPOINT   = "tds.did.local.serviceEndpoint";
    private static final String AUDIT_DB_URL          = "tds.audit.db.url";
    private static final String AUDIT_DB_USER         = "tds.audit.db.user";
    private static final String AUDIT_DB_PASS         = "tds.audit.db.pass";

    @Override
    public String name() {
        return "TDS Blockchain (FISCO BCOS) Identity Extension";
    }

    @Override
    public void initialize(ServiceExtensionContext context) {
        var monitor = context.getMonitor();
        monitor.info("[Identity] Initializing TDS DID Identity extension...");

        boolean didEnabled = context.getSetting(DID_ENABLED, true);
        boolean chainMasterEnabled = context.getSetting(CHAIN_MASTER_ENABLED, false);
        if (!didEnabled) {
            monitor.warning("[Identity] DID service disabled by tds.did.enabled=false.");
            context.registerService(DidService.class, new NoopDidService(monitor));
            return;
        }

        String localDid = context.getSetting(LOCAL_NODE_DID, "");
        String localPubKey = context.getSetting(LOCAL_NODE_PUBKEY, "");
        String localEndpoint = context.getSetting(LOCAL_NODE_ENDPOINT, "");

        if (!chainMasterEnabled) {
            var localDidService = new LocalDidService(
                    monitor,
                    context.getSetting(AUDIT_DB_URL, "jdbc:mysql://127.0.0.1:3306/tds_audit?useSSL=false"),
                    context.getSetting(AUDIT_DB_USER, "root"),
                    context.getSetting(AUDIT_DB_PASS, "CHANGE_ME_BEFORE_DEPLOY"));
            context.registerService(DidService.class, localDidService);

            if (localDidService.isReady() && !localDid.isBlank()) {
                var doc = DidDocument.newActive(localDid, localPubKey, localEndpoint);
                var result = localDidService.register(doc);
                if (result.succeeded()) {
                    monitor.info("[Identity] Local node DID stored in local did_cache: " + localDid);
                } else {
                    monitor.warning("[Identity] Failed to persist local DID in did_cache: " + result.getFailureDetail());
                }
            } else {
                monitor.info("[Identity] Local DID database fallback is active, but auto-registration was skipped.");
            }

            monitor.info("[Identity] DidService registered in local-db mode. DID data will be stored in did_cache.");
            return;
        }

        // 获取底层 BCOS 客户端（由 blockchain-core 扩展提供）
        BcosClientService bcosClientService = null;
        if (context.hasService(BcosClientService.class)) {
            bcosClientService = context.getService(BcosClientService.class);
        }
        if (bcosClientService == null || !bcosClientService.isReady()) {
            monitor.warning("[Identity] BcosClientService not ready, DID calls will fail until chain connection is established.");
        }

        String registryAddress = context.getSetting(DID_REGISTRY_ADDRESS, "");
        if (registryAddress.isBlank()) {
            monitor.warning("[Identity] DIDRegistry contract address not configured (tds.did.contract.registry.address).");
        }

        var didService = new FiscoDidService(monitor, bcosClientService, registryAddress);
        context.registerService(DidService.class, didService);

        // 自动注册本节点 DID（幂等，重复调用安全）
        if (!localDid.isBlank() && bcosClientService != null && bcosClientService.isReady() && !registryAddress.isBlank()) {
            var doc = DidDocument.newActive(localDid, localPubKey, localEndpoint);
            var result = didService.register(doc);
            if (result.succeeded()) {
                monitor.info("[Identity] Local node DID confirmed on chain: " + localDid);
            } else {
                monitor.warning("[Identity] Failed to register local DID: " + result.getFailureDetail());
            }
        } else {
            monitor.info("[Identity] Skipping auto-registration (DID/chain not fully configured).");
        }

        monitor.info("[Identity] DidService registered. Peer DIDs will be verified during contract negotiation.");
    }
}
