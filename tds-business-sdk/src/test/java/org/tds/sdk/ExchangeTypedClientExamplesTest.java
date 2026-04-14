package org.tds.sdk;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 目录、谈判、传输与完整交换流程的强类型 SDK 示例测试。
 */
class ExchangeTypedClientExamplesTest extends AbstractTypedClientHttpTest {

    /** 验证目录请求会带上 Provider DSP 地址并解析返回数据集。 */
    @Test
    void requestCatalog_example() {
        // Arrange
        server.stubJson("POST", "/v3/catalog/request", """
                {"dcat:dataset":[{"@id":"asset-001","properties":{"name":"Risk Asset"}}]}
                """);

        // Act
        var result = client.requestCatalog(new TdsTypedSpaceClient.CatalogRequest(
                "http://tds-edc-connector:8183/api/protocol/2025-1",
                "tds-provider-participant",
                null,
                null,
                null,
                "dataspace-protocol-http:2025-1",
                new TdsTypedSpaceClient.QuerySpec("QuerySpec", 0, 20, null)));

        // Assert
        assertTrue(server.lastRequest().body().contains("\"counterPartyAddress\":\"http://tds-edc-connector:8183/api/protocol/2025-1\""));
        assertEquals("asset-001", result.datasets().getFirst().id());
        assertEquals("Risk Asset", result.datasets().getFirst().properties().name());
    }

    /** 验证谈判列表接口会返回强类型谈判记录。 */
    @Test
    void listNegotiations_example() {
        // Arrange
        server.stubJson("POST", "/v3/contractnegotiations/request", """
                [{"@id":"neg-001","state":"FINALIZED","contractAgreementId":"agreement-001"}]
                """);

        // Act
        var result = client.listNegotiations(new TdsTypedSpaceClient.PageQuery(0, 20));

        // Assert
        assertEquals("neg-001", result.items().getFirst().id());
    }

    /** 验证单笔谈判详情会解析为强类型对象。 */
    @Test
    void getNegotiation_example() {
        // Arrange
        server.stubJson("GET", "/v3/contractnegotiations/neg-001", """
                {"@id":"neg-001","state":"FINALIZED","contractAgreementId":"agreement-001"}
                """);

        // Act
        var result = client.getNegotiation("neg-001");

        // Assert
        assertEquals("agreement-001", result.contractAgreementId());
    }

    /** 验证发起谈判时，permissions 和 callback 都通过强类型对象传递。 */
    @Test
    void startNegotiation_example() {
        // Arrange
        server.stubJson("POST", "/v3/contractnegotiations", """
                {"@id":"neg-001","message":"submitted"}
                """);

        var result = client.startNegotiation(new TdsTypedSpaceClient.NegotiationRequest(
                "http://tds-edc-connector:8183/api/protocol/2025-1",
                null,
                null,
                "tds-provider-participant",
                "dataspace-protocol-http:2025-1",
                "offer-001",
                "asset-001",
                null,
                java.util.List.of(new TdsTypedSpaceClient.NegotiationPermission("use", "asset-001", null)),
                null,
                null,
                "http://tds-edc-consumer:8183/api/protocol/2025-1",
                null));

        // Assert
        assertTrue(server.lastRequest().body().contains("\"@type\":\"ContractRequest\""));
        assertEquals("neg-001", result.id());
    }

    /** 验证传输列表会返回强类型传输记录。 */
    @Test
    void listTransfers_example() {
        // Arrange
        server.stubJson("POST", "/v3/transferprocesses/request", """
                [{"@id":"tp-001","state":"COMPLETED","contractId":"agreement-001"}]
                """);

        // Act
        var result = client.listTransfers(new TdsTypedSpaceClient.PageQuery(0, 20));

        // Assert
        assertEquals("tp-001", result.items().getFirst().id());
    }

    /** 验证单笔传输详情可读取状态字段。 */
    @Test
    void getTransfer_example() {
        // Arrange
        server.stubJson("GET", "/v3/transferprocesses/tp-001", """
                {"@id":"tp-001","state":"COMPLETED","contractId":"agreement-001"}
                """);

        // Act
        var result = client.getTransfer("tp-001");

        // Assert
        assertEquals("COMPLETED", result.state());
    }

    /** 验证发起传输时，请求体使用真实对象字段而不是原始 JSON。 */
    @Test
    void startTransfer_example() {
        // Arrange
        server.stubJson("POST", "/v3/transferprocesses", """
                {"@id":"tp-001","message":"submitted"}
                """);

        // Act
        var result = client.startTransfer(new TdsTypedSpaceClient.TransferRequest(
                "asset-001", "agreement-001", "http://tds-edc-connector:8183/api/protocol/2025-1",
                null, null, null, "dataspace-protocol-http:2025-1", "HttpData-PUSH",
                "http://receiver:9000/push", null, null,
                "requester-01", "org-consumer", "ticket-001", "risk-audit"));

        // Assert
        assertTrue(server.lastRequest().body().contains("\"assetId\":\"asset-001\""));
        assertEquals("tp-001", result.id());
    }

    /** 验证合同状态聚合接口可以读取链上与本地审计信息。 */
    @Test
    void getContract_example() {
        // Arrange
        server.stubJson("GET", "/tds/contracts/agreement-001", """
                {"contractId":"agreement-001","onChain":{"status":"COMPLETED"},"localAudit":{"transferId":"tp-001","status":"COMPLETED"}}
                """);

        // Act
        var result = client.getContract("agreement-001");

        // Assert
        assertEquals("COMPLETED", result.onChain().status());
        assertEquals("tp-001", result.localAudit().transferId());
    }

    /** 验证传输审计接口返回强类型审计记录。 */
    @Test
    void getTransferAudit_example() {
        // Arrange
        server.stubJson("GET", "/tds/transfers/tp-001", """
                {"id":1,"transferId":"tp-001","status":"COMPLETED","connectorId":"connector-a"}
                """);

        // Act
        var result = client.getTransferAudit("tp-001");

        // Assert
        assertEquals("connector-a", result.connectorId());
    }

    /** 验证高阶交换接口会串起谈判、传输和业务补录，并返回聚合对象。 */
    @Test
    void startDataExchange_example() {
        // Arrange
        server.stubJson("POST", "/v3/contractnegotiations", """
                {"@id":"neg-001"}
                """);
        server.stubJson("GET", "/v3/contractnegotiations/neg-001", """
                {"@id":"neg-001","state":"FINALIZED","contractAgreementId":"agreement-001"}
                """);
        server.stubJson("POST", "/v3/transferprocesses", """
                {"@id":"tp-001"}
                """);
        server.stubJson("POST", "/tds/business/transfers", """
                {"id":1,"transferId":"tp-001","contractId":"agreement-001"}
                """);

        var result = client.startDataExchange(new TdsTypedSpaceClient.DataExchangeStartRequest(
                null,
                new TdsTypedSpaceClient.NegotiationRequest(
                        "http://tds-edc-connector:8183/api/protocol/2025-1", null, null,
                        "tds-provider-participant", "dataspace-protocol-http:2025-1",
                        "offer-001", "asset-001", null,
                        java.util.List.of(new TdsTypedSpaceClient.NegotiationPermission("use", "asset-001", null)),
                        null, null, "http://tds-edc-consumer:8183/api/protocol/2025-1", null),
                new TdsTypedSpaceClient.TransferRequest(
                        "asset-001", null, "http://tds-edc-connector:8183/api/protocol/2025-1",
                        null, null, null, "dataspace-protocol-http:2025-1", "HttpData-PUSH",
                        "http://receiver:9000/push", null, null,
                        "requester-01", "org-consumer", "ticket-001", "risk-audit"),
                new TdsTypedSpaceClient.BusinessTransferRequest(
                        null, null, "asset-001", "connector-a", "Provider A",
                        "publisher-01", "org-provider", "dept-risk", "requester-01",
                        "org-consumer", "ticket-001", "risk-audit", "did:tds:provider"),
                true, 10L, 10L));

        // Assert
        assertEquals("neg-001", result.negotiationId());
        assertEquals("agreement-001", result.contractAgreementId());
        assertEquals("tp-001", result.transferId());
        assertEquals("agreement-001", result.negotiation().finalState().contractAgreementId());
    }

    /** 验证交换状态聚合接口会把传输、审计、业务台账与合同状态汇总。 */
    @Test
    void getExchangeStatus_example() {
        // Arrange
        server.stubJson("GET", "/v3/transferprocesses/tp-001", """
                {"@id":"tp-001","state":"COMPLETED","contractId":"agreement-001"}
                """);
        server.stubJson("GET", "/tds/transfers/tp-001", """
                {"transferId":"tp-001","status":"COMPLETED"}
                """);
        server.stubJson("GET", "/tds/business/transfers/tp-001", """
                {"transferId":"tp-001","settlementStatus":"ANCHORED"}
                """);
        server.stubJson("GET", "/tds/contracts/agreement-001", """
                {"contractId":"agreement-001","onChain":{"status":"COMPLETED"}}
                """);

        // Act
        var result = client.getExchangeStatus(new TdsTypedSpaceClient.ExchangeStatusRequest(null, "tp-001", null));

        // Assert
        assertEquals("tp-001", result.transferId());
        assertEquals("tp-001", result.transfer().id());
        assertEquals("ANCHORED", result.businessTransfer().settlementStatus());
        assertEquals("ANCHORED", result.statusSummary().settlementStatus());
        assertTrue(result.statusSummary().completed());
    }
}
