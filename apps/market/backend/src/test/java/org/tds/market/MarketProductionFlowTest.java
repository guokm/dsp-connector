package org.tds.market;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.tds.market.domain.application.MarketApplicationService;
import org.tds.market.domain.application.MarketRepository;
import org.tds.market.domain.model.MarketModels.CreateOrderRequest;
import org.tds.market.domain.model.MarketModels.EnterpriseAssetPublishedEvent;
import org.tds.market.domain.model.MarketModels.EnterpriseMembershipAuthorizedEvent;
import org.tds.market.domain.model.MarketModels.RegisterAccountRequest;

class MarketProductionFlowTest {
    @Test
    void enterprisePublishToPersonalConsumeClosedLoopIsIdempotent() {
        var service = new MarketApplicationService(new MarketRepository());
        var verificationCode = LocalDate.now().format(DateTimeFormatter.ofPattern("yyMMdd"));
        var registeredAccount = service.registerAccount(new RegisterAccountRequest(
                "flow-user",
                "13800008888",
                "flow-user@example.com",
                "闭环验证用户",
                "PERSONAL",
                verificationCode));
        assertEquals("acct-flow-user", registeredAccount.accountId());

        var membershipSync = service.syncEnterpriseMembership(new EnterpriseMembershipAuthorizedEvent(
                "market.enterprise.membership-authorized.v1",
                "evt-production-flow-membership-001",
                "2026-04-23T12:30:00Z",
                "tenant-b",
                "org-b",
                "ENTERPRISE_MEMBER",
                "flow-user",
                registeredAccount.accountId(),
                List.of("DATA_APPLICANT"),
                "UPSERT",
                "2026-04-23T12:30:00Z",
                "2027-04-23T12:30:00Z"));
        assertEquals("SYNCED", membershipSync.status());
        assertTrue(service.contexts(registeredAccount.accountId()).stream().anyMatch(item -> "org-b".equals(item.subjectOrgId())));

        var syncResult = service.syncEnterpriseAsset(new EnterpriseAssetPublishedEvent(
                "market.enterprise.asset-published.v1",
                "evt-production-flow-asset-001",
                "2026-04-23T13:00:00Z",
                "tenant-a",
                "org-a",
                "asset-production-flow",
                "publish-production-flow-001",
                1,
                "UPSERT",
                Map.of(
                        "title", "生产闭环测试资产",
                        "summary", "企业协同空间审批后同步到市场的生产闭环资产",
                        "category", "生产验证",
                        "tags", List.of("enterprise-space", "production-flow"),
                        "visibility", "PUBLIC",
                        "pricingMode", "DISPLAY_LEDGER_ONLY",
                        "connectorId", "connector-a",
                        "providerDid", "did:tds:connector-a")));
        assertEquals("SYNCED", syncResult.status());
        assertEquals("listing-asset-production-flow", syncResult.listingId());

        var replay = service.syncEnterpriseAsset(new EnterpriseAssetPublishedEvent(
                "market.enterprise.asset-published.v1",
                "evt-production-flow-asset-001",
                "2026-04-23T13:00:00Z",
                "tenant-a",
                "org-a",
                "asset-production-flow",
                "publish-production-flow-001",
                1,
                "UPSERT",
                Map.of("title", "生产闭环测试资产", "visibility", "PUBLIC", "connectorId", "connector-a")));
        assertEquals("duplicate event replay", replay.message());

        var order = service.createOrderForPrincipal(registeredAccount.accountId(), new CreateOrderRequest(
                syncResult.listingId(),
                "PERSONAL",
                "personal-flow-user",
                "connector-market-hosted",
                registeredAccount.accountId(),
                "个人用户在市场申请并使用企业资产",
                "MARKET_WORKSPACE"));
        assertEquals(registeredAccount.accountId(), order.applicantAccountId());
        assertEquals("SUBMITTED", order.approvalStatus());

        var approved = service.approveOrder(order.orderId());
        assertEquals("EXCHANGE_INTENT_CREATED", approved.exchangeStatus());
        assertTrue(service.outboxEvents().stream()
                .anyMatch(item -> order.orderId().equals(item.aggregateId())
                        && order.orderId().equals(item.payload().get("orderId"))));

        var sts = service.issueStsForOrder(order.orderId());
        assertEquals("ACTIVE", sts.status());
        assertNotNull(sts.tokenFingerprint());

        var exchange = service.startExchange(order.orderId());
        assertEquals("COMPLETED", exchange.exchangeStatus());
        assertTrue(service.deliveriesForAccount(registeredAccount.accountId()).stream().anyMatch(item -> order.orderId().equals(item.orderId())));
        assertTrue(service.billingsForAccount(registeredAccount.accountId()).records().stream().anyMatch(item -> order.orderId().equals(item.orderId())));
        assertTrue(service.audits(order.orderId()).records().stream().anyMatch(item -> item.businessId().equals(order.orderId())));
        assertTrue(service.functionalChecks().schemaStatus().contains("schema.sql/init.sql"));
    }
}
