package org.tds.market;

import static org.hamcrest.Matchers.is;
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
class MarketSecurityContractTest {
    private static final String ADMIN_TOKEN = "Bearer market-admin-demo-token";
    private static final String USER_TOKEN = "Bearer market-lisi-demo-token";

    @Autowired
    private MockMvc mockMvc;

    @Test
    void portalAndAdminNamespacesRejectAnonymousRequests() throws Exception {
        mockMvc.perform(get("/api/data-market/portal/orders"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/data-market/admin/connectors"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void legacyUnsafeWritesRequireAdminOrPortalIdentity() throws Exception {
        mockMvc.perform(post("/api/data-market/orders/order-demo-001/approve"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/api/data-market/orders/order-demo-001/approve")
                        .header("Authorization", USER_TOKEN))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/data-market/orders/order-demo-001/approve")
                        .header("Authorization", ADMIN_TOKEN))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code", is("0")));
    }

    @Test
    void portalOrderCreationUsesAuthenticatedBearerPrincipal() throws Exception {
        mockMvc.perform(post("/api/data-market/orders")
                        .header("Authorization", USER_TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "listingId":"listing-device-health",
                                  "consumerSubjectType":"PERSONAL",
                                  "consumerOrgId":"personal-lisi",
                                  "consumerConnectorId":"connector-market-hosted",
                                  "applicantAccountId":"acct-zhangsan",
                                  "usagePurpose":"legacy portal-safe create",
                                  "deliveryMode":"MARKET_WORKSPACE"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.applicantAccountId", is("acct-lisi")));
    }

    @Test
    void accountEndpointsUseAuthenticatedSessionAndBlockImpersonation() throws Exception {
        mockMvc.perform(get("/api/data-market/accounts/me")
                        .header("Authorization", USER_TOKEN))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.accountId", is("acct-lisi")));

        mockMvc.perform(get("/api/data-market/accounts/me")
                        .header("Authorization", ADMIN_TOKEN))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.accountId", is("acct-market-admin")));

        mockMvc.perform(get("/api/data-market/accounts/me/contexts")
                        .header("Authorization", USER_TOKEN)
                        .param("accountId", "acct-market-admin"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code", is("403")));
    }

    @Test
    void publicListingRejectsNonPublicAssets() throws Exception {
        mockMvc.perform(get("/api/data-market/public/listings/listing-credit-risk"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code", is("404")));
    }

    @Test
    void integrationNamespaceRequiresServiceToken() throws Exception {
        mockMvc.perform(post("/api/data-market/integration/enterprise/assets/sync")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/api/data-market/integration/enterprise/assets/sync")
                        .header("Authorization", USER_TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isForbidden());
    }
}
