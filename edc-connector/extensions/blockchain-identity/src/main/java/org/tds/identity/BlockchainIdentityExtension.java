package org.tds.identity;

import org.eclipse.edc.runtime.metamodel.annotation.Extension;
import org.eclipse.edc.spi.system.ServiceExtension;
import org.eclipse.edc.spi.system.ServiceExtensionContext;
import org.tds.core.bcos.BcosClientService;
import org.tds.identity.client.IdentityServiceClient;
import org.tds.identity.model.DidDocument;

import java.util.LinkedHashMap;
import java.util.Map;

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
    private static final String LOCAL_NODE_INDUSTRY   = "tds.did.local.industry";
    private static final String PARTICIPANT_ID        = "edc.participant.id";
    private static final String AUDIT_DB_URL          = "tds.audit.db.url";
    private static final String AUDIT_DB_USER         = "tds.audit.db.user";
    private static final String AUDIT_DB_PASS         = "tds.audit.db.pass";
    private static final String IDENTITY_SERVICE_BASE_URL = "tds.identity.service.base-url";
    private static final String IDENTITY_SERVICE_API_KEY = "tds.identity.service.api-key";
    private static final String IDENTITY_SERVICE_TIMEOUT_MS = "tds.identity.service.timeout.ms";
    private static final String IDENTITY_BOOTSTRAP_STRICT = "tds.identity.bootstrap.strict";
    private static final String IDENTITY_LOCAL_DISPLAY_NAME = "tds.identity.local.display-name";
    private static final String IDENTITY_LOCAL_ORGANIZATION_ID = "tds.identity.local.organization-id";
    private static final String IDENTITY_LOCAL_ORGANIZATION_NAME = "tds.identity.local.organization-name";
    private static final String IDENTITY_LOCAL_TYPE = "tds.identity.local.identity-type";
    private static final String IDENTITY_LOCAL_FIELDS = "tds.identity.local.fields";
    private static final String IDENTITY_LOCAL_BOOTSTRAP_CREDENTIAL = "tds.identity.local.bootstrap-credential";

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
        String localIndustry = context.getSetting(LOCAL_NODE_INDUSTRY, "");
        var participantId = context.getSetting(PARTICIPANT_ID, "");

        var identityServiceClient = new IdentityServiceClient(
                monitor,
                true,
                context.getSetting(IDENTITY_SERVICE_BASE_URL, ""),
                context.getSetting(IDENTITY_SERVICE_API_KEY, ""),
                context.getSetting(IDENTITY_SERVICE_TIMEOUT_MS, 15000L)
        );
        context.registerService(IdentityServiceClient.class, identityServiceClient);

        if (!chainMasterEnabled) {
            var localDidService = new LocalDidService(
                    monitor,
                    context.getSetting(AUDIT_DB_URL, "jdbc:mysql://127.0.0.1:3306/tds_audit?useSSL=false"),
                    context.getSetting(AUDIT_DB_USER, "root"),
                    context.getSetting(AUDIT_DB_PASS, "CHANGE_ME_BEFORE_DEPLOY"));
            context.registerService(DidService.class, localDidService);

            if (localDidService.isReady() && !localDid.isBlank()) {
                var doc = DidDocument.newActive(localDid, localPubKey, localEndpoint, localIndustry);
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
            bootstrapLocalIdentityProfile(context, identityServiceClient, participantId, localDid, localEndpoint, localIndustry,
                    context.getSetting(IDENTITY_BOOTSTRAP_STRICT, false));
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
            var doc = DidDocument.newActive(localDid, localPubKey, localEndpoint, localIndustry);
            var result = didService.register(doc);
            if (result.succeeded()) {
                monitor.info("[Identity] Local node DID confirmed on chain: " + localDid);
            } else {
                monitor.warning("[Identity] Failed to register local DID: " + result.getFailureDetail());
            }
        } else {
            monitor.info("[Identity] Skipping auto-registration (DID/chain not fully configured).");
        }

        bootstrapLocalIdentityProfile(context, identityServiceClient, participantId, localDid, localEndpoint, localIndustry,
                context.getSetting(IDENTITY_BOOTSTRAP_STRICT, false));
        monitor.info("[Identity] DidService registered. Peer DIDs will be verified during contract negotiation.");
    }

    private void bootstrapLocalIdentityProfile(ServiceExtensionContext context,
            IdentityServiceClient identityServiceClient,
            String participantId,
            String localDid,
            String localEndpoint,
            String localIndustry,
            boolean strictBootstrap) {
        if (identityServiceClient == null || !identityServiceClient.isEnabled() || localDid == null || localDid.isBlank()) {
            if (strictBootstrap) {
                throw new IllegalStateException("Identity bootstrap strict mode is enabled, but identity-service is unavailable or local DID is blank.");
            }
            return;
        }

        var fields = new LinkedHashMap<String, Object>(parseIdentityFields(context.getSetting(IDENTITY_LOCAL_FIELDS, "")));
        if (localIndustry != null && !localIndustry.isBlank()) {
            fields.putIfAbsent("industry", localIndustry);
        }

        var payload = new LinkedHashMap<String, Object>();
        payload.put("identityId", firstNonBlank(localDid, participantId));
        payload.put("participantId", firstNonBlank(participantId));
        payload.put("did", firstNonBlank(localDid));
        payload.put("displayName", context.getSetting(IDENTITY_LOCAL_DISPLAY_NAME, "Local Connector Identity"));
        payload.put("organizationId", context.getSetting(IDENTITY_LOCAL_ORGANIZATION_ID, ""));
        payload.put("organizationName", context.getSetting(IDENTITY_LOCAL_ORGANIZATION_NAME, ""));
        payload.put("identityType", context.getSetting(IDENTITY_LOCAL_TYPE, "CONNECTOR"));
        payload.put("serviceEndpoint", firstNonBlank(localEndpoint));
        payload.put("issuerDid", firstNonBlank(localDid));
        payload.put("status", "ACTIVE");
        payload.put("identityFields", fields);

        var upsertResult = identityServiceClient.upsertProfile(payload);
        if (upsertResult.failed()) {
            if (strictBootstrap) {
                throw new IllegalStateException("Failed to bootstrap local identity profile: " + upsertResult.getFailureDetail());
            }
            context.getMonitor().warning("[Identity] Failed to bootstrap local identity profile: " + upsertResult.getFailureDetail());
            return;
        }

        if (context.getSetting(IDENTITY_LOCAL_BOOTSTRAP_CREDENTIAL, true)) {
            var credentialResult = identityServiceClient.issueCredential(Map.of(
                    "identityId", payload.get("identityId"),
                    "did", firstNonBlank(localDid),
                    "participantId", firstNonBlank(participantId),
                    "credentialType", "TdsConnectorIdentityCredential",
                    "vcFormat", "JSON_LD_VC"
            ));
            if (credentialResult.failed()) {
                if (strictBootstrap) {
                    throw new IllegalStateException("Local identity profile bootstrapped, but default credential issuance failed: "
                            + credentialResult.getFailureDetail());
                }
                context.getMonitor().warning("[Identity] Local identity profile bootstrapped, but default credential issuance failed: "
                        + credentialResult.getFailureDetail());
            }
        }
    }

    private Map<String, String> parseIdentityFields(String raw) {
        if (raw == null || raw.isBlank()) {
            return Map.of();
        }

        var fields = new LinkedHashMap<String, String>();
        for (var entry : raw.split("[,\\n]+")) {
            var normalized = entry == null ? "" : entry.trim();
            if (normalized.isBlank()) {
                continue;
            }
            var separator = normalized.indexOf('=');
            if (separator <= 0 || separator == normalized.length() - 1) {
                continue;
            }
            var key = normalized.substring(0, separator).trim();
            var value = normalized.substring(separator + 1).trim();
            if (!key.isBlank() && !value.isBlank()) {
                fields.put(key, value);
            }
        }
        return fields;
    }

    private String firstNonBlank(String... values) {
        if (values == null) {
            return "";
        }
        for (var value : values) {
            if (value != null && !value.isBlank()) {
                return value.trim();
            }
        }
        return "";
    }
}
