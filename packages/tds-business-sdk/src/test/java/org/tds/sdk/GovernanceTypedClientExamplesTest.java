package org.tds.sdk;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 治理、状态和节点发现相关的强类型 SDK 示例测试。
 */
class GovernanceTypedClientExamplesTest extends AbstractTypedClientHttpTest {

    /** 验证状态接口会返回链路 readiness 和身份模式。 */
    @Test
    void getStatus_example() {
        // Arrange
        server.stubJson("GET", "/tds/status", """
                {"blockchain":{"enabled":true,"ready":true},"did":{"ready":true,"localDid":"did:tds:local-node"},
                 "contractAnchoring":{"service":"DataContractNotary","ready":true},
                 "audit":{"service":"TransferAuditService","ready":true},
                 "businessLedger":{"service":"BusinessUsageService","ready":true},
                 "token":{"service":"IncentiveToken","ready":true},
                 "wallet":{"service":"AllianceChainPersonalWallet","enabled":true,"ready":true},
                 "identityIssuer":{"service":"TDS Identity Issuer","enabled":true,"ready":true,"issuerDid":"did:tds:issuer"},
                 "identity":{"managementAuthMode":"legacy-api-key","managementAuthConfigured":true,"protocolIdentityMode":"iam-mock","businessAuthEnabled":false}}
                """);

        // Act
        var result = client.getStatus();

        // Assert
        assertTrue(result.blockchain().ready());
        assertEquals("did:tds:local-node", result.did().localDid());
        assertEquals("did:tds:issuer", result.identityIssuer().issuerDid());
        assertEquals("legacy-api-key", result.identity().managementAuthMode());
        assertFalse(result.identity().businessAuthEnabled());
    }

    /** 验证持久化落点接口会返回控制面、钱包和区块链说明。 */
    @Test
    void getPersistence_example() {
        // Arrange
        server.stubJson("GET", "/tds/persistence", """
                {"controlPlane":{"database":"tds-edc-postgres","engine":"PostgreSQL","stores":[{"name":"assets","description":"EDC AssetIndex SQL store"}]},
                 "auditAndRewards":{"database":"tds-mysql","tables":[{"name":"audit_log","description":"Local transfer audit cache"}]},
                 "walletService":{"service":"tds-wallet-service","tables":[{"name":"user_wallet_account","description":"Digital wallet account registry"}]},
                 "identityService":{"service":"tds-identity-service","tables":[{"name":"identity_profile","description":"Identity registry"}]},
                 "blockchain":{"network":"FISCO BCOS","contracts":[{"name":"DIDRegistry","description":"DID identities"}]}}
                """);

        // Act
        var result = client.getPersistence();

        // Assert
        assertEquals("tds-edc-postgres", result.controlPlane().database());
        assertEquals("assets", result.controlPlane().stores().getFirst().name());
        assertEquals("tds-identity-service", result.identityService().service());
        assertEquals("FISCO BCOS", result.blockchain().network());
    }

    /** 验证 DID 注册接口能返回链上文档。 */
    @Test
    void registerDid_example() {
        // Arrange
        server.stubJson("POST", "/tds/dids", """
                {"ready":true,"document":{"did":"did:tds:provider-001","serviceEndpoint":"http://provider/api/protocol/2025-1","active":true}}
                """);

        // Act
        var result = client.registerDid(new TdsTypedSpaceClient.DidRegistrationRequest(
                "did:tds:provider-001", "tds-provider-participant", "Provider Connector",
                "org-provider", "Provider Org", "CONNECTOR",
                "cHViLWtleQ==", "http://provider/api/protocol/2025-1",
                "org-provider", null, java.util.Map.of("industry", "finance"), true,
                null, null, true));

        // Assert
        assertTrue(server.lastRequest().body().contains("\"did\":\"did:tds:provider-001\""));
        assertTrue(result.ready());
        assertEquals("did:tds:provider-001", result.document().did());
    }

    /** 验证 DID 解析接口能返回强类型文档。 */
    @Test
    void resolveDid_example() {
        // Arrange
        server.stubJson("GET", "/tds/dids/did:tds:provider-001", """
                {"ready":true,"document":{"did":"did:tds:provider-001","serviceEndpoint":"http://provider/api/protocol/2025-1","active":true}}
                """);

        // Act
        var result = client.resolveDid("did:tds:provider-001");

        // Assert
        assertEquals("did:tds:provider-001", result.document().did());
        assertEquals("http://provider/api/protocol/2025-1", result.document().serviceEndpoint());
    }

    /** 验证本地节点目录查询参数会被正确拼到请求中。 */
    @Test
    void listNodes_example() {
        // Arrange
        server.stubJson("GET", "/tds/nodes", """
                {"localDid":"did:tds:local-node","items":[{"did":"did:tds:provider-001","protocolAddress":"http://provider:8183/api/protocol/2025-1","local":false}]}
                """);

        // Act
        var result = client.listNodes(new TdsTypedSpaceClient.NodeListRequest("provider", false, 20, true));

        // Assert
        assertEquals("keyword=provider&includeInactive=false&includeLocal=true&limit=20", server.lastRequest().query());
        assertEquals("did:tds:local-node", result.localDid());
        assertEquals("did:tds:provider-001", result.items().getFirst().did());
    }

    /** 验证按 DID 主动发现节点时，会返回链上或缓存解析结果。 */
    @Test
    void discoverNode_example() {
        // Arrange
        server.stubJson("POST", "/tds/nodes/discover", """
                {"did":"did:tds:provider-001","protocolAddress":"http://provider:8183/api/protocol/2025-1","source":"CHAIN_RESOLVE"}
                """);

        // Act
        var result = client.discoverNode(new TdsTypedSpaceClient.NodeDiscoveryRequest("did:tds:provider-001"));

        // Assert
        assertTrue(server.lastRequest().body().contains("did:tds:provider-001"));
        assertEquals("CHAIN_RESOLVE", result.source());
    }

    /** 验证链上节点同步接口会返回本次同步结果。 */
    @Test
    void syncNodes_example() {
        // Arrange
        server.stubJson("POST", "/tds/nodes/sync", """
                {"localDid":"did:tds:local-node","offset":0,"limit":100,"includeInactive":false,"syncedCount":1,
                 "items":[{"did":"did:tds:provider-001","protocolAddress":"http://provider:8183/api/protocol/2025-1"}]}
                """);

        // Act
        var result = client.syncNodes(new TdsTypedSpaceClient.NodeSyncRequest(0, 100, false));

        // Assert
        assertEquals(1, result.syncedCount());
        assertEquals("did:tds:provider-001", result.items().getFirst().did());
    }

    /** 验证 SDK 能通过 discoverNode 组合出可直接使用的协议地址。 */
    @Test
    void resolveNodeAddressByDid_example() {
        // Arrange
        server.stubJson("POST", "/tds/nodes/discover", """
                {"did":"did:tds:provider-001","protocolAddress":"http://provider:8183/api/protocol/2025-1"}
                """);

        // Act
        var result = client.resolveNodeAddressByDid("did:tds:provider-001");

        // Assert
        assertEquals("did:tds:provider-001", result.did());
        assertEquals("http://provider:8183/api/protocol/2025-1", result.protocolAddress());
    }
}
