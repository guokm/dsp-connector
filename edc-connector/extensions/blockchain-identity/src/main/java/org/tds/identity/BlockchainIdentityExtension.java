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

    @Override
    public String name() {
        return "TDS Blockchain (FISCO BCOS) Identity Extension";
    }

    @Override
    public void initialize(ServiceExtensionContext context) {
        var monitor = context.getMonitor();
        monitor.info("[Identity] Initializing TDS DID Identity extension...");

        boolean enabled = context.getSetting(CHAIN_MASTER_ENABLED, false) && context.getSetting(DID_ENABLED, true);
        if (!enabled) {
            monitor.warning("[Identity] DID service disabled. Set tds.chain.master.enabled=true to activate chain identity.");
            // 注册空实现，防止其他模块 NPE
            context.registerService(DidService.class, new NoopDidService(monitor));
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
        String localDid      = context.getSetting(LOCAL_NODE_DID, "");
        String localPubKey   = context.getSetting(LOCAL_NODE_PUBKEY, "");
        String localEndpoint = context.getSetting(LOCAL_NODE_ENDPOINT, "");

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

    // ---------- no-op fallback ----------

    /**
     * 当 DID 功能被禁用时使用，所有 verify() 调用返回 true（允许通过），
     * 其余调用返回错误，避免隐式 NPE。
     */
    private static class NoopDidService implements DidService {
        private final org.eclipse.edc.spi.monitor.Monitor m;
        NoopDidService(org.eclipse.edc.spi.monitor.Monitor m) { this.m = m; }

        @Override
        public org.eclipse.edc.spi.result.ServiceResult<DidDocument> register(DidDocument doc) {
            m.debug("[Identity][noop] register called for " + doc.getDid());
            return org.eclipse.edc.spi.result.ServiceResult.success(doc);
        }

        @Override
        public org.eclipse.edc.spi.result.ServiceResult<DidDocument> resolve(String did) {
            return org.eclipse.edc.spi.result.ServiceResult.unexpected("DID service is disabled");
        }

        @Override
        public boolean verify(String did) {
            return false;
        }

        @Override
        public boolean isReady() {
            return false;
        }

        @Override
        public org.eclipse.edc.spi.result.ServiceResult<Void> deactivate(String did) {
            return org.eclipse.edc.spi.result.ServiceResult.unexpected("DID service is disabled");
        }
    }
}
