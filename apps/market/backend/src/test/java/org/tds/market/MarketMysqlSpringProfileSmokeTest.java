package org.tds.market;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.tds.market.app.bootstrap.MarketApplication;
import org.tds.market.domain.account.infrastructure.persistence.MarketAuthPersistence;
import org.tds.market.domain.listing.infrastructure.persistence.MarketListingPersistence;
import org.tds.market.domain.application.MarketApplicationService;
import org.tds.market.domain.model.MarketModels.EnterpriseAssetPublishedEvent;
import org.tds.market.domain.model.MarketModels.CreateOrderRequest;
import org.tds.market.domain.order.infrastructure.persistence.MarketFlowPersistence;
import org.tds.market.domain.order.infrastructure.persistence.MarketOrderPersistence;

@SpringBootTest(classes = MarketApplication.class, properties = {
        "spring.profiles.active=mysql",
        "server.port=0"
})
@EnabledIfSystemProperty(named = "market.mysql.spring.url", matches = ".+")
class MarketMysqlSpringProfileSmokeTest {
    @Autowired
    private MarketApplicationService service;

    @Autowired
    private MarketAuthPersistence authPersistence;

    @Autowired
    private MarketListingPersistence listingPersistence;

    @Autowired
    private MarketOrderPersistence orderPersistence;

    @Autowired
    private MarketFlowPersistence flowPersistence;

    @DynamicPropertySource
    static void mysqlProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", () -> System.getProperty("market.mysql.spring.url"));
        registry.add("spring.datasource.username", () -> System.getProperty("market.mysql.spring.user", "root"));
        registry.add("spring.datasource.password", () -> System.getProperty("market.mysql.spring.password", "root"));
    }

    @Test
    void mysqlProfileWiresMybatisAuthAndListingPersistenceAsSourceOfTruth() {
        assertNotNull(authPersistence);
        assertNotNull(listingPersistence);
        assertNotNull(orderPersistence);
        assertNotNull(flowPersistence);
        assertEquals("mysql-mybatis-plus-auth-listing-order-flow-source-of-truth", service.functionalChecks().persistenceMode());
        assertEquals("平台运营官", service.currentAccount().displayName());

        var suffix = String.valueOf(System.nanoTime());
        var result = service.syncEnterpriseAsset(new EnterpriseAssetPublishedEvent(
                "market.enterprise.asset-published.v1",
                "evt-mybatis-listing-" + suffix,
                "2026-04-24T12:00:00Z",
                "tenant-a",
                "org-a",
                "asset-mybatis-listing-" + suffix,
                "publish-mybatis-listing-" + suffix,
                1,
                "UPSERT",
                Map.of(
                        "title", "MyBatis Listing 验证资产",
                        "summary", "验证 market_listing 通过 MyBatis-Plus 持久化和读取",
                        "category", "生产契约",
                        "tags", List.of("enterprise-space", "mybatis-listing"),
                        "visibility", "PUBLIC",
                        "pricingMode", "DISPLAY_LEDGER_ONLY",
                        "connectorId", "connector-a",
                        "providerDid", "did:tds:connector-a")));

        assertEquals("SYNCED", result.status());
        assertEquals(result.listingId(), service.publicListing(result.listingId()).listingId());
        assertEquals(result.syncRecordId(), listingPersistence.syncRecordByEventId("evt-mybatis-listing-" + suffix).syncRecordId());

        var order = service.createOrderForPrincipal("acct-lisi", new CreateOrderRequest(
                result.listingId(),
                "PERSONAL",
                "personal-lisi",
                "connector-market-hosted",
                "acct-lisi",
                "MyBatis 订单持久化验证",
                "MARKET_WORKSPACE"));
        assertEquals(order.orderId(), orderPersistence.orderById(order.orderId()).orderId());

        var approved = service.approveOrder(order.orderId());
        assertEquals("EXCHANGE_INTENT_CREATED", approved.exchangeStatus());
        var outbox = orderPersistence.outboxByCommandKey("exchange:" + order.orderId());
        assertNotNull(outbox);
        assertEquals(order.orderId(), outbox.payload().get("orderId"));

        var sts = service.issueStsForOrder(order.orderId());
        assertEquals("ACTIVE", sts.status());
        assertEquals(sts.grantId(), flowPersistence.activeGrantByOrderId(order.orderId()).grantId());

        var exchange = service.startExchange(order.orderId());
        assertEquals("COMPLETED", exchange.exchangeStatus());
        assertEquals(exchange.executionId(), flowPersistence.exchangeByOrderId(order.orderId()).executionId());
        assertEquals(1, flowPersistence.billingsForAccount("acct-lisi", List.of("personal-lisi")).stream()
                .filter(item -> order.orderId().equals(item.orderId()))
                .count());
        assertEquals("COMPLETED", orderPersistence.outboxByCommandKey("exchange:" + order.orderId()).status());
    }
}
