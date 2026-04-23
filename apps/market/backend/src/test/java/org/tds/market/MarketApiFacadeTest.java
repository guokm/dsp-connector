package org.tds.market;

import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.tds.market.app.web.MarketAdminController;
import org.tds.market.app.web.MarketController;
import org.tds.market.app.web.MarketPortalController;
import org.tds.market.app.web.MarketPublicController;
import org.tds.market.domain.application.MarketApplicationService;
import org.tds.market.domain.application.MarketRepository;

class MarketApiFacadeTest {
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        var service = new MarketApplicationService(new MarketRepository());
        this.mockMvc = MockMvcBuilders.standaloneSetup(
                        new MarketController(service),
                        new MarketPublicController(service),
                        new MarketPortalController(service),
                        new MarketAdminController(service))
                .build();
    }

    @Test
    void keepsLegacyDataMarketApiAvailable() throws Exception {
        mockMvc.perform(get("/api/data-market/overview"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code", is("0")))
                .andExpect(jsonPath("$.data.metrics.length()", greaterThanOrEqualTo(3)));
    }

    @Test
    void exposesPublicPortalAndAdminSemanticApis() throws Exception {
        mockMvc.perform(get("/api/data-market/public/listings"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code", is("0")))
                .andExpect(jsonPath("$.data.records.length()", greaterThanOrEqualTo(2)))
                .andExpect(jsonPath("$.data.records[*].visibility", hasItem("PUBLIC")))
                .andExpect(jsonPath("$.data.records[*].visibility", not(hasItem("ENTERPRISE_ONLY"))));

        mockMvc.perform(get("/api/data-market/portal/orders"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code", is("0")))
                .andExpect(jsonPath("$.data.records").isArray());

        mockMvc.perform(get("/api/data-market/admin/connectors"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code", is("0")))
                .andExpect(jsonPath("$.data.records.length()", greaterThanOrEqualTo(4)));
    }

    @Test
    void portalOrderAndDraftActionsUsePortalNamespace() throws Exception {
        mockMvc.perform(post("/api/data-market/portal/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "listingId":"listing-device-health",
                                  "consumerSubjectType":"PERSONAL",
                                  "consumerOrgId":"personal-lisi",
                                  "consumerConnectorId":"connector-market-hosted",
                                  "applicantAccountId":"acct-lisi",
                                  "usagePurpose":"用户端申请资产",
                                  "deliveryMode":"MARKET_WORKSPACE"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code", is("0")))
                .andExpect(jsonPath("$.data.approvalStatus", is("SUBMITTED")));

        mockMvc.perform(post("/api/data-market/portal/drafts")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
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
}
