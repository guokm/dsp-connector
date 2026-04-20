package org.tds.sdk;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 身份颁发模块强类型 SDK 示例测试。
 */
class IdentityTypedClientExamplesTest extends AbstractTypedClientHttpTest {

    /** 验证身份颁发服务状态接口会返回发行者 DID 和支持的 VC 类型。 */
    @Test
    void getIdentityIssuerStatus_example() {
        // Arrange
        server.stubJson("GET", "/tds/identity/status", """
                {"service":"TDS Identity Issuer","enabled":true,"ready":true,
                 "issuerDid":"did:tds:identity-issuer","issuerName":"TDS Identity Issuer",
                 "protocolMode":"dcp-prepared","supportedFormats":["JSON_LD_VC"],
                 "supportedCredentialTypes":["TdsConnectorIdentityCredential"]}
                """);

        // Act
        var result = client.getIdentityIssuerStatus();

        // Assert
        assertTrue(result.ready());
        assertEquals("did:tds:identity-issuer", result.issuerDid());
        assertEquals("TdsConnectorIdentityCredential", result.supportedCredentialTypes().getFirst());
    }

    /** 验证身份主档写入请求会使用真实对象承载 identityFields。 */
    @Test
    void upsertIdentityProfile_example() {
        // Arrange
        server.stubJson("POST", "/tds/identity/profiles", """
                {"identityId":"identity-provider-001","participantId":"tds-provider-participant",
                 "did":"did:tds:provider-node","identityType":"CONNECTOR","status":"ACTIVE",
                 "identityFields":{"industry":"finance","memberLevel":"gold"}}
                """);

        // Act
        var result = client.upsertIdentityProfile(new TdsTypedSpaceClient.IdentityProfileRequest(
                "identity-provider-001",
                "tds-provider-participant",
                "did:tds:provider-node",
                "Provider Connector",
                "org-provider",
                "Provider Org",
                "CONNECTOR",
                "https://provider.example.com/api/protocol/2025-1",
                "did:tds:identity-issuer",
                "ACTIVE",
                Map.of("industry", "finance", "memberLevel", "gold")));

        // Assert
        assertTrue(server.lastRequest().body().contains("\"identityFields\""));
        assertTrue(server.lastRequest().body().contains("\"industry\":\"finance\""));
        assertTrue(server.lastRequest().body().contains("\"memberLevel\":\"gold\""));
        assertEquals("identity-provider-001", result.identityId());
        assertEquals("finance", String.valueOf(result.identityFields().get("industry")));
    }

    /** 验证身份主档分页接口会返回 total 和强类型列表。 */
    @Test
    void listIdentityProfiles_example() {
        // Arrange
        server.stubJson("GET", "/tds/identity/profiles", """
                {"offset":0,"limit":10,"total":1,
                 "items":[{"identityId":"identity-provider-001","participantId":"tds-provider-participant",
                 "did":"did:tds:provider-node","identityType":"CONNECTOR","status":"ACTIVE",
                 "identityFields":{"industry":"finance"}}]}
                """);

        // Act
        var result = client.listIdentityProfiles(new TdsTypedSpaceClient.IdentityProfileListRequest(
                "tds-provider-participant", null, "CONNECTOR", "ACTIVE", 0, 10));

        // Assert
        assertEquals("participantId=tds-provider-participant&identityType=CONNECTOR&status=ACTIVE&offset=0&limit=10", server.lastRequest().query());
        assertEquals(1, result.total());
        assertEquals("identity-provider-001", result.items().getFirst().identityId());
    }

    /** 验证签发 VC 时 additionalClaims 会并入请求体。 */
    @Test
    void issueIdentityCredential_example() {
        // Arrange
        server.stubJson("POST", "/tds/identity/credentials/issue", """
                {"credentialId":"vc-001","identityId":"identity-provider-001","participantId":"tds-provider-participant",
                 "did":"did:tds:provider-node","credentialType":"TdsConnectorIdentityCredential",
                 "vcFormat":"JSON_LD_VC","credentialStatus":"ISSUED",
                 "identityFields":{"industry":"finance"},
                 "subject":{"industry":"finance","memberLevel":"gold"}}
                """);

        // Act
        var result = client.issueIdentityCredential(new TdsTypedSpaceClient.IdentityCredentialIssueRequest(
                "vc-001",
                "identity-provider-001",
                "tds-provider-participant",
                "did:tds:provider-node",
                "TdsConnectorIdentityCredential",
                "JSON_LD_VC",
                "did:tds:identity-issuer",
                "2027-12-31T23:59:59Z",
                Map.of("memberLevel", "gold")));

        // Assert
        assertTrue(server.lastRequest().body().contains("\"additionalClaims\":{\"memberLevel\":\"gold\"}"));
        assertEquals("vc-001", result.credentialId());
        assertEquals("ISSUED", result.credentialStatus());
    }

    /** 验证凭证撤销接口会把 reason 传给后端，并返回更新后的凭证状态。 */
    @Test
    void revokeIdentityCredential_example() {
        // Arrange
        server.stubJson("POST", "/tds/identity/credentials/vc-001/revoke", """
                {"credentialId":"vc-001","credentialStatus":"REVOKED","revocationReason":"manual-revoke"}
                """);

        // Act
        var result = client.revokeIdentityCredential("vc-001",
                new TdsTypedSpaceClient.IdentityCredentialRevokeRequest("manual-revoke"));

        // Assert
        assertTrue(server.lastRequest().body().contains("\"reason\":\"manual-revoke\""));
        assertEquals("REVOKED", result.credentialStatus());
        assertEquals("manual-revoke", result.revocationReason());
    }
}
