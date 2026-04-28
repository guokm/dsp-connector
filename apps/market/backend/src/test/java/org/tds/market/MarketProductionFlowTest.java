package org.tds.market;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.tds.market.domain.application.ConnectorCatalogClient.CatalogFetchResult;
import org.tds.market.domain.application.EnterpriseAssetDetailClient.DetailFetchResult;
import org.tds.market.domain.application.MarketApplicationService;
import org.tds.market.domain.application.MarketRepository;
import org.tds.market.domain.model.MarketModels.AssetDetailSnapshot;
import org.tds.market.domain.model.MarketModels.CreateOrderRequest;
import org.tds.market.domain.model.MarketModels.EnterpriseAssetPublishedEvent;
import org.tds.market.domain.model.MarketModels.EnterpriseMembershipAuthorizedEvent;
import org.tds.market.domain.model.MarketModels.RegisterAccountRequest;
import org.springframework.web.server.ResponseStatusException;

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
        assertThrows(ResponseStatusException.class, () -> service.publicListingDetail(syncResult.listingId()));

        var published = service.approveListingForMarket(syncResult.listingId(), Map.of("comment", "市场确认发布"));
        assertEquals("MARKET_APPROVED", published.get("marketReviewStatus"));
        assertEquals("PROVIDER_CATALOG_VERIFIED", published.get("trustedSpaceStatus"));
        assertNotNull(service.publicListing(syncResult.listingId()));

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

    @Test
    void enterpriseApprovedListingRequiresMarketApprovalBeforeCatalogVerifiedAssetAndSanitizedDetailSync() {
        var service = new MarketApplicationService(new MarketRepository());

        var draft = service.submitDraftForPrincipal("acct-zhangsan", Map.of(
                "subjectContextId", "ctx-org-b",
                "title", "企业 B 发布到市场的供应链资产",
                "themeDomain", "供应链",
                "sensitivityLevel", "L2",
                "pricingMode", "DISPLAY_LEDGER_ONLY",
                "detailUrl", "https://enterprise-b.example.com/assets/supply-chain-001",
                "detailApi", "/api/assets/supply-chain-001"));
        var draftId = (String) draft.get("draftId");
        assertTrue(service.walletProjectionsForAccount("acct-zhangsan").toString().contains("wallet-org-b"));
        assertThrows(ResponseStatusException.class, () -> service.submitDraftForPrincipal("acct-lisi", Map.of(
                "title", "个人账号不能发布资产草稿",
                "themeDomain", "个人",
                "sensitivityLevel", "L1",
                "pricingMode", "FREE")));
        assertThrows(ResponseStatusException.class,
                () -> service.approveListingForMarket("listing-device-health", Map.of("comment", "不能绕过企业审批工作流")));

        var listingPayload = new LinkedHashMap<String, Object>();
        listingPayload.put("title", "企业 B 供应链脱敏明细");
        listingPayload.put("summary", "企业治理审批通过后同步给市场的资产摘要");
        listingPayload.put("description", "市场端只能展示企业端脱敏后的介绍信息。");
        listingPayload.put("category", "供应链");
        listingPayload.put("tags", List.of("enterprise-space", "market-review"));
        listingPayload.put("visibility", "PUBLIC");
        listingPayload.put("pricingMode", "DISPLAY_LEDGER_ONLY");
        listingPayload.put("connectorId", "connector-b");
        listingPayload.put("providerDid", "did:tds:connector-b");
        listingPayload.put("approvalStatus", "APPROVED");
        listingPayload.put("approvalProof", "enterprise-approval-proof-001");
        listingPayload.put("detailUrl", "https://enterprise-b.example.com/assets/supply-chain-001");
        listingPayload.put("detailApi", "/api/assets/supply-chain-001");
        listingPayload.put("token", "must-not-leak");
        listingPayload.put("AssetDataAddress", "jdbc:mysql://internal-db/sensitive");
        listingPayload.put("fields", List.of(Map.of(
                "name", "region",
                "type", "string",
                "secretColumn", "internal_region_code")));

        var syncResult = service.syncEnterpriseAsset(new EnterpriseAssetPublishedEvent(
                "market.enterprise.asset-published.v1",
                "evt-market-review-asset-001",
                "2026-04-23T13:00:00Z",
                "tenant-b",
                "org-b",
                draftId,
                "publish-market-review-001",
                1,
                "UPSERT",
                listingPayload));
        assertEquals("SYNCED", syncResult.status());
        assertEquals("listing-" + draftId, syncResult.listingId());
        assertTrue(service.publishWorkflows().toString().contains("MARKET_REVIEW_PENDING"));

        var approved = service.approveListingForMarket(syncResult.listingId(), Map.of("comment", "市场确认企业审批有效并发布"));
        assertEquals("MARKET_APPROVED", approved.get("marketReviewStatus"));
        assertEquals("PROVIDER_CATALOG_VERIFIED", approved.get("trustedSpaceStatus"));
        assertEquals("SYNCED", approved.get("detailSyncStatus"));
        assertNotNull(approved.get("trustedSpaceAssetId"));

        var snapshot = assertInstanceOf(AssetDetailSnapshot.class, approved.get("detailSnapshot"));
        assertEquals("SYNCED", snapshot.syncStatus());
        assertTrue(snapshot.sanitizerWarnings().contains("stripped:token"));
        assertTrue(snapshot.sanitizerWarnings().contains("stripped:AssetDataAddress"));
        assertTrue(snapshot.sanitizerWarnings().contains("stripped:secretColumn"));
        var publicDetail = service.publicListingDetail(syncResult.listingId()).toString();
        assertTrue(publicDetail.contains("企业治理审批通过后同步给市场的资产摘要"));
        assertFalse(publicDetail.contains("must-not-leak"));
        assertFalse(publicDetail.contains("jdbc:mysql"));
        assertFalse(publicDetail.contains("internal_region_code"));
        assertFalse(publicDetail.contains("https://enterprise-b.example.com/assets/supply-chain-001"));
        assertFalse(publicDetail.contains("/api/assets/supply-chain-001"));

        var catalogVerifyEvents = service.outboxEvents().stream()
                .filter(item -> "PROVIDER_CATALOG_VERIFY".equals(item.eventType())
                        && syncResult.listingId().equals(item.aggregateId()))
                .count();
        assertEquals(0, service.outboxEvents().stream()
                .filter(item -> "TRUSTED_SPACE_CREATE_ASSET".equals(item.eventType())
                        && syncResult.listingId().equals(item.aggregateId()))
                .count());
        var replay = service.approveListingForMarket(syncResult.listingId(), Map.of("comment", "重复审批不应重复校验企业 Catalog"));
        assertEquals(approved.get("trustedSpaceAssetId"), replay.get("trustedSpaceAssetId"));
        assertEquals(catalogVerifyEvents, service.outboxEvents().stream()
                .filter(item -> "PROVIDER_CATALOG_VERIFY".equals(item.eventType())
                        && syncResult.listingId().equals(item.aggregateId()))
                .count());

        var rejectedPayload = new LinkedHashMap<>(listingPayload);
        rejectedPayload.put("approvalStatus", "REJECTED");
        var rejectedSync = service.syncEnterpriseAsset(new EnterpriseAssetPublishedEvent(
                "market.enterprise.asset-published.v1",
                "evt-market-review-asset-rejected-001",
                "2026-04-23T13:30:00Z",
                "tenant-b",
                "org-b",
                "asset-rejected-by-enterprise",
                "publish-market-review-rejected-001",
                1,
                "UPSERT",
                rejectedPayload));
        assertThrows(ResponseStatusException.class,
                () -> service.approveListingForMarket(rejectedSync.listingId(), Map.of("comment", "不应越过企业审批")));
    }

    @Test
    void listingPublishesOnlyAfterDetailSyncAndRetryPathsReachPublicCatalog() {
        var repository = new MarketRepository();
        var detailAttempts = new AtomicInteger();
        repository.setEnterpriseAssetDetailClient(command -> {
            if (detailAttempts.getAndIncrement() == 0) {
                throw new IllegalStateException("enterprise detail service unavailable");
            }
            return new DetailFetchResult("SYNCED", command.fallbackPayload(), null);
        });
        var service = new MarketApplicationService(repository);
        var event = new EnterpriseAssetPublishedEvent(
                "market.enterprise.asset-published.v1",
                "evt-detail-retry-asset-001",
                "2026-04-23T13:00:00Z",
                "tenant-b",
                "org-b",
                "asset-detail-retry",
                "publish-detail-retry-001",
                1,
                "UPSERT",
                Map.of(
                        "title", "详情补偿发布资产",
                        "summary", "详情同步成功后才能公开",
                        "visibility", "PUBLIC",
                        "connectorId", "connector-b",
                        "providerDid", "did:tds:connector-b",
                        "detailUrl", "https://enterprise-b.example.com/assets/detail-retry"));

        var sync = service.syncEnterpriseAsset(event);
        var firstApproval = service.approveListingForMarket(sync.listingId(), Map.of("comment", "先审批但详情失败"));
        assertEquals("PROVIDER_CATALOG_VERIFIED", firstApproval.get("trustedSpaceStatus"));
        assertEquals("FAILED_RETRYABLE", firstApproval.get("detailSyncStatus"));
        assertEquals("PENDING_REVIEW", service.listing(sync.listingId()).listingStatus());
        assertThrows(ResponseStatusException.class, () -> service.publicListingDetail(sync.listingId()));

        var retryDetail = service.retryDetailSync(sync.listingId());
        assertEquals("SYNCED", retryDetail.get("detailSyncStatus"));
        assertEquals("ACTIVE", service.listing(sync.listingId()).listingStatus());
        assertNotNull(service.publicListingDetail(sync.listingId()));
    }

    @Test
    void catalogVerificationRetryPublishesAfterSuccessfulCatalogFetchAndDetailSync() {
        var repository = new MarketRepository();
        var catalogAttempts = new AtomicInteger();
        repository.setConnectorCatalogClient(connector -> {
            if (catalogAttempts.getAndIncrement() == 0) {
                throw new IllegalStateException("provider catalog unavailable");
            }
            return new CatalogFetchResult(
                    connector.managementBaseUrl() + "/catalog",
                    "{}",
                    List.of(Map.of(
                            "assetId", "asset-create-retry",
                            "listingId", "listing-asset-create-retry",
                            "globalAssetKey", "did:tds:connector-b:asset-create-retry:v1",
                            "detailUrl", "https://enterprise-b.example.com/assets/create-retry")),
                    "SYNCED");
        });
        var service = new MarketApplicationService(repository);
        var event = new EnterpriseAssetPublishedEvent(
                "market.enterprise.asset-published.v1",
                "evt-create-retry-asset-001",
                "2026-04-23T13:00:00Z",
                "tenant-b",
                "org-b",
                "asset-create-retry",
                "publish-create-retry-001",
                1,
                "UPSERT",
                Map.of(
                        "title", "企业 Catalog 补偿发布资产",
                        "summary", "Catalog 校验重试成功后公开",
                        "visibility", "PUBLIC",
                        "connectorId", "connector-b",
                        "providerDid", "did:tds:connector-b",
                        "detailUrl", "https://enterprise-b.example.com/assets/create-retry"));

        var sync = service.syncEnterpriseAsset(event);
        var firstApproval = service.approveListingForMarket(sync.listingId(), Map.of("comment", "首次 Catalog 校验失败"));
        assertEquals("PROVIDER_CATALOG_VERIFY_FAILED_RETRYABLE", firstApproval.get("trustedSpaceStatus"));
        assertEquals("PENDING_REVIEW", service.listing(sync.listingId()).listingStatus());
        assertThrows(ResponseStatusException.class, () -> service.publicListingDetail(sync.listingId()));

        var retryCreate = service.retryCreateAsset(sync.listingId());
        assertEquals("PROVIDER_CATALOG_VERIFIED", retryCreate.get("trustedSpaceStatus"));
        assertEquals("SYNCED", retryCreate.get("detailSyncStatus"));
        assertEquals("ACTIVE", service.listing(sync.listingId()).listingStatus());
        assertNotNull(service.publicListingDetail(sync.listingId()));
    }

    @Test
    void draftDetailUrlRejectsPrivateOrLocalTargets() {
        var service = new MarketApplicationService(new MarketRepository());
        assertThrows(ResponseStatusException.class, () -> service.submitDraftForPrincipal("acct-zhangsan", Map.of(
                "subjectContextId", "ctx-org-b",
                "title", "内网地址资产",
                "themeDomain", "供应链",
                "sensitivityLevel", "L2",
                "pricingMode", "DISPLAY_LEDGER_ONLY",
                "detailUrl", "http://10.0.0.5/assets/internal")));
        assertThrows(ResponseStatusException.class, () -> service.submitDraftForPrincipal("acct-zhangsan", Map.of(
                "subjectContextId", "ctx-org-b",
                "title", "本地地址资产",
                "themeDomain", "供应链",
                "sensitivityLevel", "L2",
                "pricingMode", "DISPLAY_LEDGER_ONLY",
                "detailUrl", "http://[::1]/assets/internal")));
    }
}
