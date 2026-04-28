package org.tds.market;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;
import org.tds.market.domain.application.MarketApplicationService;
import org.tds.market.domain.application.MarketRepository;
import org.tds.market.domain.application.TrustedSpaceExchangeAdapter;
import org.tds.market.domain.model.MarketModels.CreateOrderRequest;
import org.tds.market.domain.model.MarketModels.ProductionCapability;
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
                "PERSONAL",
                LocalDate.now().format(DateTimeFormatter.ofPattern("yyMMdd"))));
        assertEquals("acct-wangwu", account.accountId());
        assertTrue(service.contexts(account.accountId()).stream().anyMatch(item -> item.subjectType().equals("PERSONAL")));

        var challenge = service.connectorChallenge("connector-a");
        assertNotNull(challenge);
        var connector = service.verifyConnectorChallenge("connector-a");
        assertEquals("VALID", connector.trustStatus());
    }

    @Test
    void rejectsRegistrationWhenMobileVerificationCodeIsWrong() {
        var service = service();

        assertThrows(ResponseStatusException.class, () -> service.registerAccount(new RegisterAccountRequest(
                "wrong-code-user",
                "13800000099",
                "wrong-code@example.com",
                "验证码错误用户",
                "PERSONAL",
                "000000")));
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

    @Test
    void functionalChecksExposeProductionReadinessGaps() {
        var service = service();
        var checks = service.functionalChecks();

        assertTrue(checks.ssoStatus().contains("OIDC"));
        assertTrue(checks.accountCollaborationStatus().contains("enterprise member"));
        assertTrue(checks.connectorGovernanceStatus().contains("Connector registry"));
        assertTrue(checks.identityIssuanceStatus().contains("identity-service"));
        assertTrue(checks.productionCapabilities().stream()
                .map(ProductionCapability::capabilityCode)
                .anyMatch("LINUX_IMAGE_PUBLISH"::equals));
        assertTrue(checks.productionGaps().stream()
                .map(ProductionCapability::capabilityCode)
                .anyMatch("SSO_GATEWAY"::equals));
        assertTrue(checks.productionGaps().stream()
                .map(ProductionCapability::capabilityCode)
                .anyMatch("IDENTITY_SERVICE_ADAPTER"::equals));
        assertTrue(checks.productionGaps().stream()
                .map(ProductionCapability::capabilityCode)
                .anyMatch("TRUSTED_SPACE_ADAPTER"::equals));

        var readiness = service.productionReadiness();
        assertEquals("PRODUCTION_DATA_MARKET_ARCHITECTURE.md", readiness.get("architectureDocument"));
        assertEquals("BLOCKED", readiness.get("summary"));
        assertEquals("AUTHORITATIVE_VIA_TRUSTED_SPACE_BASE", readiness.get("walletAuthorityStatus"));
        assertTrue(checks.productionGaps().stream()
                .anyMatch(item -> item.envKey().contains("TDS_IDENTITY_SERVICE_BASE_URL")
                        && item.remediationHint().contains("Market 只保存")));
    }

    @Test
    void failedStsAdapterResultDoesNotMarkOrderTrusted() {
        var repository = new MarketRepository();
        repository.setTrustedSpaceExchangeAdapter(new TrustedSpaceExchangeAdapter() {
            @Override
            public StsTokenIssue issueStsToken(org.tds.market.domain.model.MarketModels.IssueStsRequest request) {
                var issuedAt = LocalDateTime.now();
                return new StsTokenIssue(
                        "sts-failed-test",
                        "failed-token",
                        "FAILED",
                        issuedAt,
                        issuedAt.plusMinutes(5),
                        "adapter failed intentionally");
            }

            @Override
            public DataExchangeStart startDataExchange(DataExchangeCommand command) {
                throw new UnsupportedOperationException("exchange should not start after failed STS");
            }
        });
        var service = new MarketApplicationService(repository);
        var order = service.createOrder(new CreateOrderRequest(
                "listing-device-health",
                "PERSONAL",
                "personal-lisi",
                "connector-market-hosted",
                "acct-lisi",
                "失败 STS 适配器验证",
                "MARKET_WORKSPACE"));
        service.approveOrder(order.orderId());

        var sts = service.issueStsForOrder(order.orderId());

        assertEquals("FAILED", sts.status());
        var current = service.order(order.orderId());
        assertEquals("FAILED", current.trustStatus());
        assertNull(current.stsGrantId());
        assertTrue(service.outboxEvents().stream()
                .anyMatch(item -> item.aggregateId().equals(order.orderId()) && "FAILED".equals(item.status())));
    }

    @Test
    void issuerAuthorizationSubjectCredentialCatalogAndSnapshotsAreClosedLoop() {
        var service = service();

        var authorization = service.grantIssuerAuthorization("org-a", java.util.Map.of(
                "credentialTypes", java.util.List.of("TdsEnterpriseMemberCredential"),
                "scopes", java.util.List.of("IDENTITY_ISSUE")));
        assertEquals("ACTIVE", authorization.status());

        var binding = service.issueSubjectCredential(java.util.Map.of(
                "issuerOrgId", "org-a",
                "subjectAccountId", "acct-zhangsan",
                "subjectOrgId", "org-b",
                "credentialType", "TdsEnterpriseMemberCredential"));
        assertEquals("ACTIVE", binding.status());
        assertTrue(service.subjectCredentialBindings("acct-zhangsan").stream()
                .anyMatch(item -> item.bindingId().equals(binding.bindingId())));

        service.syncCatalog("connector-a");
        assertTrue(service.catalogSnapshots("connector-a").stream()
                .anyMatch(item -> "SYNCED".equals(item.syncStatus())));

        var policy = service.upsertApprovalPolicy("listing-device-health", java.util.Map.of("approvalMode", "OPEN"));
        assertEquals("OPEN", policy.approvalMode());
        var order = service.createOrder(new CreateOrderRequest(
                "listing-device-health",
                "PERSONAL",
                "personal-lisi",
                "connector-market-hosted",
                "acct-lisi",
                "免审批资产自动进入可信空间流程",
                "MARKET_WORKSPACE"));
        assertEquals("APPROVED", order.approvalStatus());

        service.issueStsForOrder(order.orderId());
        service.startExchange(order.orderId());

        assertTrue(service.exchangeStatusEvents(order.orderId()).stream()
                .anyMatch(item -> "COMPLETED".equals(item.exchangeStatus())));
        assertTrue(service.walletSnapshots("personal-lisi").stream()
                .anyMatch(item -> "LOCAL_DEMO_UNVERIFIED".equals(item.signatureVerified())));
        assertTrue(service.settlementSnapshots(order.orderId()).stream()
                .anyMatch(item -> "SETTLED".equals(item.status())));
        assertTrue(service.archiveAuditTrail().size() > 0);
    }


    @Test
    void orderCreationRejectsSubjectWithoutValidIdentityBeforeStsOrExchange() {
        var service = service();

        var error = assertThrows(ResponseStatusException.class, () -> service.createOrder(new CreateOrderRequest(
                "listing-device-health",
                "ENTERPRISE",
                "org-a",
                "connector-a",
                "acct-lisi",
                "无有效企业主体凭证时应被阻断",
                "OBJECT_STORAGE")));

        assertEquals(409, error.getStatusCode().value());
        assertTrue(error.getReason().contains("有效身份凭证"));
    }

    @Test
    @SuppressWarnings("unchecked")
    void publicListingDetailExposesOnlyExplicitPublicEnterpriseLinks() {
        var service = service();
        service.syncEnterpriseAsset(new org.tds.market.domain.model.MarketModels.EnterpriseAssetPublishedEvent(
                "market.enterprise.asset-published.v1",
                "event-public-detail-link",
                LocalDateTime.now().toString(),
                "tenant-a",
                "org-a",
                "asset-public-detail-link",
                "publish-public-detail-link",
                1,
                "UPSERT",
                java.util.Map.ofEntries(
                        java.util.Map.entry("title", "公开详情链接测试资产"),
                        java.util.Map.entry("summary", "公开展示仅允许显式 public 链接"),
                        java.util.Map.entry("connectorId", "connector-a"),
                        java.util.Map.entry("assetId", "asset-public-detail-link"),
                        java.util.Map.entry("visibility", "PUBLIC"),
                        java.util.Map.entry("detailUrl", "https://internal.example.com/assets/internal-detail"),
                        java.util.Map.entry("detailApi", "https://internal.example.com/api/internal-detail"),
                        java.util.Map.entry("publicDetailUrl", "https://public.example.com/assets/public-detail"),
                        java.util.Map.entry("publicDetailVisibility", "PUBLIC"),
                        java.util.Map.entry("publicDetailLabel", "企业公开说明页"),
                        java.util.Map.entry("password", "must-not-leak"))));
        service.approveListingForMarket("listing-asset-public-detail-link", java.util.Map.of("comment", "approve public detail link test"));

        var detail = service.publicListingDetail("listing-asset-public-detail-link");
        var snapshot = (java.util.Map<String, Object>) detail.get("detailSnapshot");
        var rendered = String.valueOf(snapshot);

        assertTrue(rendered.contains("https://public.example.com/assets/public-detail"));
        assertTrue(!rendered.contains("internal-detail"));
        assertTrue(!rendered.contains("must-not-leak"));
        assertTrue(!detail.containsKey("detailUrl"));
        assertTrue(!detail.containsKey("detailApi"));
    }

    @Test
    void demoModeDisabledPurgesKnownBearerSessions() {
        var repository = new MarketRepository();

        assertNotNull(repository.sessionByToken("market-admin-demo-token"));

        repository.setDemoMode(false);

        assertNull(repository.sessionByToken("market-admin-demo-token"));
        assertNull(repository.sessionByToken("market-zhangsan-demo-token"));
        assertNull(repository.sessionByToken("market-lisi-demo-token"));
    }

    private MarketApplicationService service() {
        return new MarketApplicationService(new MarketRepository());
    }
}
