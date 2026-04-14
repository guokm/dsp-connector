package org.tds.sdk;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 钱包、分账、业务台账与 Token 相关的强类型 SDK 示例测试。
 */
class WalletTypedClientExamplesTest extends AbstractTypedClientHttpTest {

    /** 验证钱包主档维护接口会回显 Connector 绑定信息。 */
    @Test
    void upsertWallet_example() {
        // Arrange
        server.stubJson("POST", "/tds/wallets", """
                {"id":1,"walletUserId":"u-provider","walletDid":"did:wallet:u-provider","connectorId":"connector-a","settlementRatioBps":6000}
                """);

        // Act
        var result = client.upsertWallet(new TdsTypedSpaceClient.WalletAccountRequest(
                "u-provider", "did:wallet:u-provider", "0xabc", "did:tds:provider",
                "connector-a", "Provider A", "Alice", "org-provider", 6000, true));

        // Assert
        assertTrue(server.lastRequest().body().contains("\"walletUserId\":\"u-provider\""));
        assertEquals("connector-a", result.connectorId());
    }

    /** 验证钱包列表接口支持按用户与 Connector 过滤。 */
    @Test
    void listWallets_example() {
        // Arrange
        server.stubJson("GET", "/tds/wallets", """
                {"items":[{"id":1,"walletUserId":"u-provider","connectorId":"connector-a"}]}
                """);

        // Act
        var result = client.listWallets(new TdsTypedSpaceClient.WalletListRequest("u-provider", null, "connector-a", 20));

        // Assert
        assertEquals("walletUserId=u-provider&connectorId=connector-a&limit=20", server.lastRequest().query());
        assertEquals("u-provider", result.items().getFirst().walletUserId());
    }

    /** 验证单个钱包查询接口会拼出 query string。 */
    @Test
    void getWallet_example() {
        // Arrange
        server.stubJson("GET", "/tds/wallets/u-provider", """
                {"id":1,"walletUserId":"u-provider","connectorId":"connector-a"}
                """);

        // Act
        var result = client.getWallet(new TdsTypedSpaceClient.WalletLookupRequest("u-provider", null, "connector-a"));

        // Assert
        assertEquals("connectorId=connector-a", server.lastRequest().query());
        assertEquals("u-provider", result.walletUserId());
    }

    /** 验证钱包 DID 充值接口会返回充值状态。 */
    @Test
    void rechargeDid_example() {
        // Arrange
        server.stubJson("POST", "/tds/wallet-recharges", """
                {"id":11,"rechargeId":"recharge-001","walletUserId":"u-provider","amount":10,"status":"ANCHORED"}
                """);

        // Act
        var result = client.rechargeDid(new TdsTypedSpaceClient.WalletRechargeRequest(
                "recharge-001", "u-provider", "did:wallet:u-provider", "0xabc", "connector-a",
                "did:tds:provider", 10L, "ops-01", "运营员", "补充余额", "MANUAL"));

        // Assert
        assertEquals("recharge-001", result.rechargeId());
        assertEquals("ANCHORED", result.status());
    }

    /** 验证充值流水接口可按状态过滤。 */
    @Test
    void listWalletRecharges_example() {
        // Arrange
        server.stubJson("GET", "/tds/wallet-recharges", """
                {"items":[{"id":11,"rechargeId":"recharge-001","status":"ANCHORED"}]}
                """);

        // Act
        var result = client.listWalletRecharges(new TdsTypedSpaceClient.WalletRechargeListRequest(
                "u-provider", "did:wallet:u-provider", null, "connector-a", "ANCHORED", 10));

        // Assert
        assertEquals("walletUserId=u-provider&walletDid=did%3Awallet%3Au-provider&connectorId=connector-a&status=ANCHORED&limit=10", server.lastRequest().query());
        assertEquals("recharge-001", result.items().getFirst().rechargeId());
    }

    /** 验证单笔充值详情读取。 */
    @Test
    void getWalletRecharge_example() {
        // Arrange
        server.stubJson("GET", "/tds/wallet-recharges/recharge-001", """
                {"id":11,"rechargeId":"recharge-001","status":"ANCHORED"}
                """);

        // Act
        var result = client.getWalletRecharge("recharge-001");

        // Assert
        assertEquals("ANCHORED", result.status());
    }

    /** 验证手工触发分账接口会返回强类型分账记录。 */
    @Test
    void triggerWalletSettlement_example() {
        // Arrange
        server.stubJson("POST", "/tds/wallet-settlements/trigger", """
                {"id":21,"settlementId":"settlement-001","transferId":"tp-001","settlementAmount":6,"status":"ANCHORED","recorded":true}
                """);

        // Act
        var result = client.triggerWalletSettlement(new TdsTypedSpaceClient.WalletSettlementTriggerRequest(
                "tp-001", "agreement-001", "asset-001", "reward-001", 10L, "0xtx", "ANCHORED"));

        // Assert
        assertEquals("settlement-001", result.settlementId());
        assertTrue(result.recorded());
    }

    /** 验证分账流水接口支持按钱包用户和 Connector 过滤。 */
    @Test
    void listWalletSettlements_example() {
        // Arrange
        server.stubJson("GET", "/tds/wallet-settlements", """
                {"items":[{"id":21,"settlementId":"settlement-001","status":"ANCHORED"}]}
                """);

        // Act
        var result = client.listWalletSettlements(new TdsTypedSpaceClient.WalletSettlementListRequest("u-provider", null, "connector-a", 10));

        // Assert
        assertEquals("walletUserId=u-provider&connectorId=connector-a&limit=10", server.lastRequest().query());
        assertEquals("settlement-001", result.items().getFirst().settlementId());
    }

    /** 验证单笔分账详情读取。 */
    @Test
    void getWalletSettlement_example() {
        // Arrange
        server.stubJson("GET", "/tds/wallet-settlements/settlement-001", """
                {"id":21,"settlementId":"settlement-001","status":"ANCHORED"}
                """);

        // Act
        var result = client.getWalletSettlement("settlement-001");

        // Assert
        assertEquals("ANCHORED", result.status());
    }

    /** 验证业务补录接口会记录用途、审批单等业务上下文。 */
    @Test
    void recordBusinessTransfer_example() {
        // Arrange
        server.stubJson("POST", "/tds/business/transfers", """
                {"id":31,"transferId":"tp-001","contractId":"agreement-001","connectorId":"connector-a","usagePurpose":"risk-audit"}
                """);

        // Act
        var result = client.recordBusinessTransfer(new TdsTypedSpaceClient.BusinessTransferRequest(
                "tp-001", "agreement-001", "asset-001", "connector-a", "Provider A",
                "publisher-01", "org-provider", "dept-risk", "requester-01", "org-consumer",
                "ticket-001", "risk-audit", "did:tds:provider"));

        // Assert
        assertEquals("risk-audit", result.usagePurpose());
    }

    /** 验证单笔业务台账详情读取。 */
    @Test
    void getBusinessTransfer_example() {
        // Arrange
        server.stubJson("GET", "/tds/business/transfers/tp-001", """
                {"id":31,"transferId":"tp-001","settlementStatus":"ANCHORED"}
                """);

        // Act
        var result = client.getBusinessTransfer("tp-001");

        // Assert
        assertEquals("ANCHORED", result.settlementStatus());
    }

    /** 验证业务分账台账列表支持按发布人与申请人过滤。 */
    @Test
    void listBusinessSettlements_example() {
        // Arrange
        server.stubJson("GET", "/tds/business/settlements", """
                {"publisherUserId":"publisher-01","requesterUserId":"requester-01","items":[{"id":31,"transferId":"tp-001","settlementStatus":"ANCHORED"}]}
                """);

        // Act
        var result = client.listBusinessSettlements(new TdsTypedSpaceClient.BusinessSettlementListRequest("publisher-01", "requester-01", 10));

        // Assert
        assertEquals("publisherUserId=publisher-01&requesterUserId=requester-01&limit=10", server.lastRequest().query());
        assertEquals("tp-001", result.items().getFirst().transferId());
    }

    /** 验证 Token 概览接口支持按节点地址查询。 */
    @Test
    void getTokens_example() {
        // Arrange
        server.stubJson("GET", "/tds/tokens", """
                {"nodeAddress":"0xabc","enabled":true,"ready":true,"balance":100,"recentRewards":[{"rewardId":"reward-001","rewardAmount":10}]}
                """);

        // Act
        var result = client.getTokens(new TdsTypedSpaceClient.TokenListRequest("0xabc", 20));

        // Assert
        assertEquals("nodeAddress=0xabc&limit=20", server.lastRequest().query());
        assertEquals(100L, result.balance());
    }

    /** 验证单节点 Token 详情可读取最近奖励。 */
    @Test
    void getToken_example() {
        // Arrange
        server.stubJson("GET", "/tds/tokens/0xabc", """
                {"nodeAddress":"0xabc","enabled":true,"ready":true,"balance":88,"recentRewards":[{"rewardId":"reward-001","rewardAmount":8}]}
                """);

        // Act
        var result = client.getToken("0xabc");

        // Assert
        assertEquals(88L, result.balance());
        assertEquals("reward-001", result.recentRewards().getFirst().rewardId());
    }
}
