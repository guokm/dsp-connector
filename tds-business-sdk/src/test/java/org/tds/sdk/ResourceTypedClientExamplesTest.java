package org.tds.sdk;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 资源域强类型 SDK 示例测试。
 */
class ResourceTypedClientExamplesTest extends AbstractTypedClientHttpTest {

    /** 验证资产列表请求会按分页条件发送，并可解析成资产对象。 */
    @Test
    void listAssets_example() {
        // Arrange
        server.stubJson("POST", "/v3/assets/request", """
                [{"@id":"asset-001","properties":{"name":"Risk Asset"},"dataAddress":{"type":"HttpData"}}]
                """);

        // Act
        var result = client.listAssets(new TdsTypedSpaceClient.PageQuery(0, 20));

        // Assert
        assertTrue(server.lastRequest().body().contains("\"offset\":0"));
        assertEquals("asset-001", result.items().getFirst().id());
    }

    /** 验证资产详情能够反序列化为强类型对象。 */
    @Test
    void getAsset_example() {
        // Arrange
        server.stubJson("GET", "/v3/assets/asset-001", """
                {"@id":"asset-001","properties":{"name":"Risk Asset"},"dataAddress":{"type":"HttpData"}}
                """);

        // Act
        var result = client.getAsset("asset-001");

        // Assert
        assertEquals("asset-001", result.id());
        assertEquals("Risk Asset", result.properties().name());
    }

    /** 验证创建资产时，请求体使用真实对象而不是 JsonNode。 */
    @Test
    void createAsset_example() {
        // Arrange
        server.stubJson("POST", "/v3/assets", """
                {"@id":"asset-001","message":"created"}
                """);

        var result = client.createAsset(new TdsTypedSpaceClient.AssetUpsertRequest(
                "asset-001",
                new TdsTypedSpaceClient.AssetProperties("Risk Asset", null, null, null, null, null, null, null, null, null),
                new TdsTypedSpaceClient.AssetDataAddress("HttpData", null, null, null, null, null, null, null, null),
                null));

        // Assert
        assertTrue(server.lastRequest().body().contains("\"@id\":\"asset-001\""));
        assertEquals("asset-001", result.id());
    }

    /** 验证策略定义列表可以解析为强类型策略对象。 */
    @Test
    void listPolicyDefinitions_example() {
        // Arrange
        server.stubJson("POST", "/v3/policydefinitions/request", """
                [{"@id":"policy-001","policy":{"@type":"odrl:Set"}}]
                """);

        // Act
        var result = client.listPolicyDefinitions(new TdsTypedSpaceClient.PageQuery(0, 10));

        // Assert
        assertEquals("policy-001", result.items().getFirst().id());
        assertEquals("odrl:Set", result.items().getFirst().policy().type());
    }

    /** 验证策略定义创建请求使用强类型 Policy 和 JSON-LD Context。 */
    @Test
    void createPolicyDefinition_example() {
        // Arrange
        server.stubJson("POST", "/v3/policydefinitions", """
                {"@id":"policy-001","message":"created"}
                """);

        var result = client.createPolicyDefinition(new TdsTypedSpaceClient.PolicyDefinitionRequest(
                "policy-001",
                new TdsTypedSpaceClient.Policy(
                        null,
                        "odrl:Set",
                        null,
                        null,
                        null,
                        null,
                        null),
                new TdsTypedSpaceClient.JsonLdContext("https://w3id.org/edc/v0.0.1/ns/", null, null, null)));

        // Assert
        assertEquals("policy-001", result.id());
    }

    /** 验证策略约束会序列化为 EDC/ODRL 校验所需的 JSON-LD 对象结构。 */
    @Test
    void createPolicyDefinition_withConstraints_usesJsonLdConstraintShape() {
        // Arrange
        server.stubJson("POST", "/v3/policydefinitions", """
                {"@id":"policy-001","message":"created"}
                """);

        client.createPolicyDefinition(new TdsTypedSpaceClient.PolicyDefinitionRequest(
                "policy-001",
                new TdsTypedSpaceClient.Policy(
                        "policy-001",
                        "odrl:Set",
                        null,
                        "asset-001",
                        java.util.List.of(new TdsTypedSpaceClient.PolicyPermission(
                                new TdsTypedSpaceClient.PolicyAction("use"),
                                "asset-001",
                                java.util.List.of(new TdsTypedSpaceClient.PolicyConstraint(
                                        "purpose",
                                        "eq",
                                        "authorized-business")))),
                        null,
                        null),
                new TdsTypedSpaceClient.JsonLdContext("https://w3id.org/edc/v0.0.1/ns/", "http://www.w3.org/ns/odrl/2/", null, null)));

        // Assert
        assertTrue(server.lastRequest().body().contains("\"odrl:leftOperand\":{\"@id\":\"edc:purpose\"}"));
        assertTrue(server.lastRequest().body().contains("\"odrl:operator\":{\"@id\":\"odrl:eq\"}"));
        assertTrue(server.lastRequest().body().contains("\"odrl:rightOperand\":{\"@value\":\"authorized-business\"}"));
    }

    /** 验证策略模板接口返回强类型上下文和策略。 */
    @Test
    void getPolicyTemplate_example() {
        // Arrange
        server.stubJson("GET", "/tds/templates/policy", """
                {"@context":{"edc":"https://w3id.org/edc/v0.0.1/ns/","odrl":"http://www.w3.org/ns/odrl/2/"},
                 "@id":"policy-001","policy":{"@type":"odrl:Set","odrl:permission":[]}}
                """);

        // Act
        var result = client.getPolicyTemplate(new TdsTypedSpaceClient.PolicyTemplateQuery(
                "policy-001", "risk-audit", "CN", "did:tds:consumer",
                "industry", "finance", "2026-01-01", "2026-12-31"));

        // Assert
        assertEquals("policyId=policy-001&purpose=risk-audit&region=CN&consumerDid=did%3Atds%3Aconsumer&identityFieldName=industry&identityFieldValue=finance&validFrom=2026-01-01&validUntil=2026-12-31", server.lastRequest().query());
        assertEquals("policy-001", result.id());
        assertEquals("odrl:Set", result.policy().type());
    }

    /** 验证合同定义列表能够返回强类型筛选条件。 */
    @Test
    void listContractDefinitions_example() {
        // Arrange
        server.stubJson("POST", "/v3/contractdefinitions/request", """
                [{"@id":"contractdef-001","accessPolicyId":"policy-001","contractPolicyId":"policy-001","assetsSelector":[]}]
                """);

        // Act
        var result = client.listContractDefinitions(new TdsTypedSpaceClient.PageQuery(0, 10));

        // Assert
        assertEquals("contractdef-001", result.items().getFirst().id());
    }

    /** 验证合同定义创建请求使用筛选条件对象。 */
    @Test
    void createContractDefinition_example() {
        // Arrange
        server.stubJson("POST", "/v3/contractdefinitions", """
                {"@id":"contractdef-001","message":"created"}
                """);

        var result = client.createContractDefinition(new TdsTypedSpaceClient.ContractDefinitionRequest(
                "contractdef-001", "policy-001", "policy-001",
                java.util.List.of(new TdsTypedSpaceClient.AssetSelectorCriterion(
                        "https://w3id.org/edc/v0.0.1/ns/id", "=", "asset-001")),
                new TdsTypedSpaceClient.JsonLdContext("https://w3id.org/edc/v0.0.1/ns/", null, null, null)));

        // Assert
        assertEquals("contractdef-001", result.id());
    }

    /** 验证合同定义模板接口会把单对象标准化成列表。 */
    @Test
    void getContractDefinitionTemplate_example() {
        // Arrange
        server.stubJson("GET", "/tds/templates/contract-definition", """
                {"@context":{"edc":"https://w3id.org/edc/v0.0.1/ns/"},
                 "@id":"contractdef-001","accessPolicyId":"policy-001","contractPolicyId":"policy-001","assetsSelector":[]}
                """);

        // Act
        var result = client.getContractDefinitionTemplate(new TdsTypedSpaceClient.ContractDefinitionTemplateQuery(
                "contractdef-001", "policy-001", "policy-001", "asset-001"));

        // Assert
        assertEquals("definitionId=contractdef-001&accessPolicyId=policy-001&contractPolicyId=policy-001&assetId=asset-001", server.lastRequest().query());
        assertEquals(1, result.items().size());
        assertEquals("contractdef-001", result.items().getFirst().id());
    }

    /** 验证合同定义模板接口支持多资产模板列表。 */
    @Test
    void getContractDefinitionTemplate_multipleAssets_example() {
        // Arrange
        server.stubJson("GET", "/tds/templates/contract-definition", """
                [
                  {"@id":"contractdef-001-asset-a","accessPolicyId":"policy-001","contractPolicyId":"policy-001","assetsSelector":[{"operandRight":"asset-a"}]},
                  {"@id":"contractdef-001-asset-b","accessPolicyId":"policy-001","contractPolicyId":"policy-001","assetsSelector":[{"operandRight":"asset-b"}]}
                ]
                """);

        // Act
        var result = client.getContractDefinitionTemplate(new TdsTypedSpaceClient.ContractDefinitionTemplateQuery(
                "contractdef-001", "policy-001", "policy-001", "asset-a,asset-b"));

        // Assert
        assertEquals(2, result.items().size());
        assertEquals("contractdef-001-asset-a", result.items().get(0).id());
        assertEquals("contractdef-001-asset-b", result.items().get(1).id());
    }

    /** 验证高阶发布接口会把资产、策略、合同定义都封装为真实对象。 */
    @Test
    void publishDataOffering_example() {
        // Arrange
        server.stubJson("POST", "/v3/assets", """
                {"@id":"asset-001"}
                """);
        server.stubJson("POST", "/v3/policydefinitions", """
                {"@id":"policy-001"}
                """);
        server.stubJson("POST", "/v3/contractdefinitions", """
                {"@id":"contractdef-001"}
                """);

        var result = client.publishDataOffering(new TdsTypedSpaceClient.PublishDataOfferingRequest(
                new TdsTypedSpaceClient.AssetUpsertRequest(
                        "asset-001",
                        new TdsTypedSpaceClient.AssetProperties("Risk Asset", null, null, null, null, null, null, null, null, null),
                        new TdsTypedSpaceClient.AssetDataAddress("HttpData", null, null, null, null, null, null, null, null),
                        null),
                new TdsTypedSpaceClient.PolicyDefinitionRequest(
                        "policy-001",
                        new TdsTypedSpaceClient.Policy(null, "odrl:Set", null, null, null, null, null),
                        new TdsTypedSpaceClient.JsonLdContext("https://w3id.org/edc/v0.0.1/ns/", null, null, null)),
                java.util.List.of(new TdsTypedSpaceClient.ContractDefinitionRequest(
                        "contractdef-001",
                        "policy-001",
                        "policy-001",
                        java.util.List.of(),
                        new TdsTypedSpaceClient.JsonLdContext("https://w3id.org/edc/v0.0.1/ns/", null, null, null)))));

        // Assert
        assertEquals("asset-001", result.assetId());
        assertEquals("policy-001", result.policyId());
        assertEquals("contractdef-001", result.contractDefinitionIds().getFirst());
    }

    /** 验证高阶发布接口遇到对象已存在时继续创建后续策略和合同定义。 */
    @Test
    void publishDataOffering_reusesExistingAssetAndContinues() {
        // Arrange
        server.stub("POST", "/v3/assets", 409, """
                [{"message":"Asset with ID asset-001 already exists","type":"ObjectConflict"}]
                """);
        server.stubJson("POST", "/v3/policydefinitions", """
                {"@id":"policy-001"}
                """);
        server.stubJson("POST", "/v3/contractdefinitions", """
                {"@id":"contractdef-001"}
                """);

        var result = client.publishDataOffering(new TdsTypedSpaceClient.PublishDataOfferingRequest(
                new TdsTypedSpaceClient.AssetUpsertRequest(
                        "asset-001",
                        new TdsTypedSpaceClient.AssetProperties("Risk Asset", null, null, null, null, null, null, null, null, null),
                        new TdsTypedSpaceClient.AssetDataAddress("HttpData", null, null, null, null, null, null, null, null),
                        null),
                new TdsTypedSpaceClient.PolicyDefinitionRequest(
                        "policy-001",
                        new TdsTypedSpaceClient.Policy(null, "odrl:Set", null, null, null, null, null),
                        new TdsTypedSpaceClient.JsonLdContext("https://w3id.org/edc/v0.0.1/ns/", null, null, null)),
                java.util.List.of(new TdsTypedSpaceClient.ContractDefinitionRequest(
                        "contractdef-001",
                        "policy-001",
                        "policy-001",
                        java.util.List.of(),
                        new TdsTypedSpaceClient.JsonLdContext("https://w3id.org/edc/v0.0.1/ns/", null, null, null)))));

        // Assert
        assertEquals("asset-001", result.assetId());
        assertEquals("policy-001", result.policyId());
        assertEquals("contractdef-001", result.contractDefinitionIds().getFirst());
        assertTrue(result.raw().path("asset").path("reused").asBoolean());
    }
}
