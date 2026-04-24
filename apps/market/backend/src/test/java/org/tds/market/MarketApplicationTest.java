package org.tds.market;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.tds.market.domain.application.MarketApplicationService;
import org.tds.market.domain.application.MarketRepository;
import org.tds.market.domain.model.MarketModels.CreateOrderRequest;
import org.tds.market.domain.model.MarketModels.RegisterAccountRequest;

class MarketApplicationTest {
    @Test
    void overviewReturnsSeededMarketMetrics() {
        var service = service();
        var overview = service.overview();

        assertTrue(overview.metrics().size() > 2);
        assertTrue(overview.hotListings().size() > 2);
        assertTrue(overview.connectorHealth().size() >= 4);
    }

    @Test
    void createsOrderThenApprovesAndStartsExchange() {
        var service = service();
        var order = service.createOrder(new CreateOrderRequest(
                "listing-device-health",
                "PERSONAL",
                "personal-lisi",
                "connector-market-hosted",
                "acct-lisi",
                "个人设备状态研究",
                "MARKET_WORKSPACE"));

        var approved = service.approveOrder(order.orderId());
        assertEquals("APPROVED", approved.approvalStatus());

        var sts = service.issueStsForOrder(order.orderId());
        assertEquals("ACTIVE", sts.status());
        assertNotNull(sts.tokenFingerprint());

        var execution = service.startExchange(order.orderId());
        assertEquals("COMPLETED", execution.exchangeStatus());
        assertNotNull(execution.contractAgreementId());
    }

    @Test
    void registersAccountAndVerifiesConnectorChallenge() {
        var service = service();
        var account = service.registerAccount(new RegisterAccountRequest(
                "wangwu",
                "13800000003",
                "wangwu@example.com",
                "王五",
                "PERSONAL"));
        assertEquals("acct-wangwu", account.accountId());
        assertTrue(service.contexts(account.accountId()).stream().anyMatch(item -> item.subjectType().equals("PERSONAL")));

        var challenge = service.connectorChallenge("connector-a");
        assertNotNull(challenge);
        var connector = service.verifyConnectorChallenge("connector-a");
        assertEquals("VALID", connector.trustStatus());
    }

    @Test
    void approvedOrderUsesOutboxBeforeTrustedSpaceResult() {
        var service = service();
        var order = service.createOrder(new CreateOrderRequest(
                "listing-device-health",
                "PERSONAL",
                "personal-lisi",
                "connector-market-hosted",
                "acct-lisi",
                "个人设备状态研究",
                "MARKET_WORKSPACE"));

        var approved = service.approveOrder(order.orderId());
        assertEquals("EXCHANGE_INTENT_CREATED", approved.exchangeStatus());
        assertTrue(service.outboxEvents().stream().anyMatch(item -> item.aggregateId().equals(order.orderId())));

        var sts = service.issueStsForOrder(order.orderId());
        assertEquals("ACTIVE", sts.status());
        var execution = service.startExchange(order.orderId());
        assertEquals("COMPLETED", execution.exchangeStatus());
        assertTrue(service.functionalChecks().counts().containsKey("deliveries"));
    }

    private MarketApplicationService service() {
        return new MarketApplicationService(new MarketRepository());
    }
}
