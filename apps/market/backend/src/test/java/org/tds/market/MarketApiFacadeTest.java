package org.tds.market;

import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;
import org.tds.market.app.bootstrap.MarketApplication;

@SpringBootTest(classes = MarketApplication.class)
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.BEFORE_EACH_TEST_METHOD)
class MarketApiFacadeTest {
    private static final String ADMIN_TOKEN = "Bearer market-admin-demo-token";
    private static final String USER_TOKEN = "Bearer market-lisi-demo-token";
    private static final String ENTERPRISE_TOKEN = "Bearer market-zhangsan-demo-token";

    @Autowired
    private MockMvc mockMvc;

    @Test
    void keepsLegacyDataMarketApiAvailable() throws Exception {
        mockMvc.perform(get("/api/data-market/overview")
                        .header("Authorization", ADMIN_TOKEN))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code", is("0")))
                .andExpect(jsonPath("$.data.metrics.length()", greaterThanOrEqualTo(3)))
                .andExpect(jsonPath("$.data.hotListings.length()", greaterThanOrEqualTo(1)))
                .andExpect(jsonPath("$.data.recentOrders.length()", greaterThanOrEqualTo(1)))
                .andExpect(jsonPath("$.data.connectorHealth.length()", greaterThanOrEqualTo(1)))
                .andExpect(jsonPath("$.data.auditTrail.length()", greaterThanOrEqualTo(1)));
    }

    @Test
    void exposesPublicPortalAndAdminSemanticApis() throws Exception {
        mockMvc.perform(get("/api/data-market/public/listings"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code", is("0")))
                .andExpect(jsonPath("$.data.records.length()", greaterThanOrEqualTo(2)))
                .andExpect(jsonPath("$.data.records[*].visibility", hasItem("PUBLIC")))
                .andExpect(jsonPath("$.data.records[*].visibility", not(hasItem("ENTERPRISE_ONLY"))));

        mockMvc.perform(get("/api/data-market/portal/orders")
                        .header("Authorization", USER_TOKEN))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code", is("0")))
                .andExpect(jsonPath("$.data.records").isArray());

        mockMvc.perform(get("/api/data-market/admin/connectors")
                        .header("Authorization", ADMIN_TOKEN))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code", is("0")))
                .andExpect(jsonPath("$.data.records.length()", greaterThanOrEqualTo(4)));
    }

    @Test
    void portalOrderAndDraftActionsUsePortalNamespace() throws Exception {
        mockMvc.perform(post("/api/data-market/portal/orders")
                        .header("Authorization", USER_TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "listingId":"listing-device-health",
                                  "consumerSubjectType":"PERSONAL",
                                  "consumerOrgId":"personal-lisi",
                                  "consumerConnectorId":"connector-market-hosted",
                                  "applicantAccountId":"acct-market-admin",
                                  "usagePurpose":"用户端申请资产",
                                  "deliveryMode":"MARKET_WORKSPACE"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code", is("0")))
                .andExpect(jsonPath("$.data.applicantAccountId", is("acct-lisi")))
                .andExpect(jsonPath("$.data.approvalStatus", is("APPROVED")));

        mockMvc.perform(post("/api/data-market/portal/drafts")
                        .header("Authorization", USER_TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title":"区域产业链景气指数",
                                  "themeDomain":"供应链",
                                  "sensitivityLevel":"L2",
                                  "pricingMode":"NEGOTIABLE"
                                }
                                """))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/data-market/portal/drafts")
                        .header("Authorization", ENTERPRISE_TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "subjectContextId":"ctx-org-b",
                                  "title":"区域产业链景气指数",
                                  "themeDomain":"供应链",
                                  "sensitivityLevel":"L2",
                                  "pricingMode":"NEGOTIABLE"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code", is("0")))
                .andExpect(jsonPath("$.data.draftStatus", is("SUBMITTED")));
    }

    @Test
    void portalAndAdminRequireAuthenticatedBearerTokens() throws Exception {
        mockMvc.perform(get("/api/data-market/portal/orders"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/data-market/overview"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/data-market/admin/connectors")
                        .header("Authorization", USER_TOKEN))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/data-market/admin/production-readiness")
                        .header("Authorization", USER_TOKEN))
                .andExpect(status().isForbidden());
    }

    @Test
    void portalPrincipalPreventsAccountIdImpersonation() throws Exception {
        mockMvc.perform(get("/api/data-market/portal/orders")
                        .header("Authorization", USER_TOKEN)
                        .param("accountId", "acct-zhangsan"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code", is("403")));

        mockMvc.perform(get("/api/data-market/portal/orders")
                        .header("Authorization", USER_TOKEN))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code", is("0")));
    }

    @Test
    void openApiEventSchemaTenantIsolationAndSecurityContractsHold() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$['paths']['/api/data-market/portal/contexts/current']").exists())
                .andExpect(jsonPath("$['paths']['/api/data-market/portal/orders/{orderId}/exchange-events']").exists())
                .andExpect(jsonPath("$['paths']['/api/data-market/integration/enterprise/assets/sync']").exists());

        mockMvc.perform(post("/api/data-market/integration/enterprise/assets/sync")
                        .header("X-Market-Service-Token", "market-dev-service-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "sourceEventId":"evt-schema-invalid",
                                  "sourceTenantId":"tenant-a",
                                  "sourceOrgId":"org-a",
                                  "sourceAssetDraftId":"asset-invalid",
                                  "operation":"UPSERT",
                                  "listing":{"title":"缺少 schemaVersion"}
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code", is("400")))
                .andExpect(jsonPath("$.message", is("schemaVersion is required")));

        mockMvc.perform(get("/api/data-market/portal/orders/order-demo-001/exchange-events")
                        .header("Authorization", USER_TOKEN))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code", is("403")));

        mockMvc.perform(post("/api/data-market/integration/enterprise/assets/sync")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void enterpriseSyncAndOutboxFlowAreIdempotent() throws Exception {
        var event = """
                {
                  "schemaVersion":"market.enterprise.asset-published.v1",
                  "sourceEventId":"evt-test-asset-001",
                  "eventTime":"2026-04-23T13:00:00Z",
                  "sourceTenantId":"tenant-a",
                  "sourceOrgId":"org-a",
                  "sourceAssetDraftId":"asset-test-published",
                  "sourcePublishOrderId":"publish-test-001",
                  "assetVersion":1,
                  "operation":"UPSERT",
                  "listing":{
                    "title":"企业协同测试资产",
                    "summary":"审批后同步到市场的测试资产",
                    "category":"协同测试",
                    "tags":["enterprise-space","sync"],
	                    "visibility":"PUBLIC",
	                    "pricingMode":"DISPLAY_LEDGER_ONLY",
	                    "connectorId":"connector-a",
	                    "providerDid":"did:tds:connector-a",
	                    "detailUrl":"https://enterprise-a.example.com/assets/test-published",
	                    "detailApi":"/api/assets/test-published"
	                  }
	                }
	                """;

        mockMvc.perform(post("/api/data-market/integration/enterprise/assets/sync")
                        .header("X-Market-Service-Token", "market-dev-service-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(event))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status", is("SYNCED")))
                .andExpect(jsonPath("$.data.listingId", is("listing-asset-test-published")));

        mockMvc.perform(post("/api/data-market/integration/enterprise/assets/sync")
                        .header("X-Market-Service-Token", "market-dev-service-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(event))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.message", is("duplicate event replay")));

        mockMvc.perform(get("/api/data-market/portal/wallet")
                        .header("Authorization", USER_TOKEN))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code", is("0")))
                .andExpect(jsonPath("$.data").isArray());

        mockMvc.perform(get("/api/data-market/admin/wallet")
                        .header("Authorization", ADMIN_TOKEN))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code", is("0")))
                .andExpect(jsonPath("$.data").isArray());

        mockMvc.perform(get("/api/data-market/admin/listings/reviews")
                        .header("Authorization", ADMIN_TOKEN))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code", is("0")))
                .andExpect(jsonPath("$.data[*].listingId", hasItem("listing-asset-test-published")))
                .andExpect(jsonPath("$.data[*].marketReviewStatus", hasItem("MARKET_REVIEW_PENDING")));

        mockMvc.perform(get("/api/data-market/public/listings/listing-asset-test-published"))
                .andExpect(status().isNotFound());

        mockMvc.perform(post("/api/data-market/admin/listings/listing-asset-test-published/approve")
                        .header("Authorization", ADMIN_TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"comment\":\"市场确认企业审批有效\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.marketReviewStatus", is("MARKET_APPROVED")))
                .andExpect(jsonPath("$.data.trustedSpaceStatus", is("PROVIDER_CATALOG_VERIFIED")))
                .andExpect(jsonPath("$.data.detailSyncStatus", is("SYNCED")));

	        mockMvc.perform(get("/api/data-market/public/listings/listing-asset-test-published"))
	                .andExpect(status().isOk())
	                .andExpect(jsonPath("$.data.publishWorkflow.trustedSpaceStatus", is("PROVIDER_CATALOG_VERIFIED")))
	                .andExpect(jsonPath("$.data.publishWorkflow.detailUrl").doesNotExist())
	                .andExpect(jsonPath("$.data.publishWorkflow.detailApi").doesNotExist())
	                .andExpect(jsonPath("$.data.detailSnapshot.syncStatus", is("SYNCED")))
	                .andExpect(jsonPath("$.data.detailSnapshot.detailUrl").doesNotExist())
	                .andExpect(jsonPath("$.data.detailSnapshot.detailApi").doesNotExist());

        mockMvc.perform(post("/api/data-market/portal/orders")
                        .header("Authorization", USER_TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "listingId":"listing-asset-test-published",
                                  "consumerSubjectType":"PERSONAL",
                                  "consumerOrgId":"personal-lisi",
                                  "consumerConnectorId":"connector-market-hosted",
                                  "applicantAccountId":"acct-zhangsan",
                                  "usagePurpose":"验证 principal 覆盖申请人",
                                  "deliveryMode":"MARKET_WORKSPACE"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.applicantAccountId", is("acct-lisi")));

        mockMvc.perform(post("/api/data-market/portal/orders")
                        .header("Authorization", USER_TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "listingId":"listing-asset-test-published",
                                  "consumerSubjectType":"PERSONAL",
                                  "consumerOrgId":"personal-lisi",
                                  "consumerConnectorId":"connector-b",
                                  "applicantAccountId":"acct-lisi",
                                  "usagePurpose":"验证不能冒用 Connector",
                                  "deliveryMode":"MARKET_WORKSPACE"
                                }
                                """))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/data-market/admin/functional-checks")
                        .header("Authorization", ADMIN_TOKEN))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.enterpriseSyncStatus", is("asset-published.v1 and membership-authorized.v1 enabled")))
                .andExpect(jsonPath("$.data.ssoStatus", is("OIDC/JWT gateway seam recorded; production IdP integration required")));

        mockMvc.perform(get("/api/data-market/admin/production-readiness")
                        .header("Authorization", ADMIN_TOKEN))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.architectureDocument", is("PRODUCTION_DATA_MARKET_ARCHITECTURE.md")))
                .andExpect(jsonPath("$.data.summary", is("BLOCKED")))
                .andExpect(jsonPath("$.data.capabilities[*].capabilityCode", hasItem("LINUX_IMAGE_PUBLISH")))
                .andExpect(jsonPath("$.data.gaps[*].capabilityCode", hasItem("SSO_GATEWAY")))
                .andExpect(jsonPath("$.data.gaps[*].capabilityCode", hasItem("IDENTITY_SERVICE_ADAPTER")))
                .andExpect(jsonPath("$.data.gaps[*].capabilityCode", hasItem("TRUSTED_SPACE_ADAPTER")))
	                .andExpect(jsonPath("$.data.gaps[*].capabilityCode", hasItem("TRUSTED_SPACE_BASE_WALLET")));
	    }

	    @Test
	    void loginSessionCanAccessEnterpriseContextsDraftsAndWallet() throws Exception {
	        var loginResult = mockMvc.perform(post("/api/data-market/accounts/login")
	                        .contentType(MediaType.APPLICATION_JSON)
	                        .content("{\"loginName\":\"zhangsan\"}"))
	                .andExpect(status().isOk())
	                .andExpect(jsonPath("$.code", is("0")))
	                .andExpect(jsonPath("$.data.account.accountId", is("acct-zhangsan")))
	                .andExpect(jsonPath("$.data.accessToken").isString())
	                .andReturn();
	        var token = com.jayway.jsonpath.JsonPath.read(loginResult.getResponse().getContentAsString(), "$.data.accessToken").toString();

	        mockMvc.perform(get("/api/data-market/accounts/me/contexts")
	                        .header("Authorization", "Bearer " + token))
	                .andExpect(status().isOk())
	                .andExpect(jsonPath("$.data[*].subjectType", hasItem("ENTERPRISE")));

	        mockMvc.perform(post("/api/data-market/portal/drafts")
	                        .header("Authorization", "Bearer " + token)
	                        .contentType(MediaType.APPLICATION_JSON)
	                        .content("""
	                                {
	                                  "subjectContextId":"ctx-org-b",
	                                  "title":"登录后企业身份发布资产",
	                                  "themeDomain":"供应链",
	                                  "sensitivityLevel":"L2",
	                                  "pricingMode":"NEGOTIABLE"
	                                }
	                                """))
	                .andExpect(status().isOk())
	                .andExpect(jsonPath("$.data.draftStatus", is("SUBMITTED")));

	        mockMvc.perform(get("/api/data-market/portal/wallet")
	                        .header("Authorization", "Bearer " + token))
	                .andExpect(status().isOk())
	                .andExpect(jsonPath("$.data[*].settlementStatus", hasItem("DISPLAY_ONLY_NO_REAL_MONEY_SETTLEMENT")));
	    }
	}
