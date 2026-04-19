package org.tds.enterprise.app.web;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.tds.enterprise.app.bootstrap.EnterpriseSpaceAppApplication;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(classes = EnterpriseSpaceAppApplication.class)
@AutoConfigureMockMvc
class PortalControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void shouldReturnOverviewWithMetrics() throws Exception {
        mockMvc.perform(get("/api/overview"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("SUCCESS"))
                .andExpect(jsonPath("$.data.metrics[0].key").value("tenants"))
                .andExpect(jsonPath("$.data.portalScopes[1]").value("伙伴门户"));
    }

    @Test
    void shouldSupportPartnerLoginLandingPage() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "username": "partner.publisher",
                                  "password": "mock-password",
                                  "tenantCode": "tenant-partner-a"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.identityType").value("PARTNER"))
                .andExpect(jsonPath("$.data.providerCode").value("tenant-partner-a-local"))
                .andExpect(jsonPath("$.data.landingPage").value("/publish-center"));
    }

    @Test
    void shouldCreatePublishDraftForExternalPartner() throws Exception {
        var token = login("partner.publisher", "tenant-partner-a");
        mockMvc.perform(post("/api/assets/publish")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", "Bearer " + token)
                        .header("X-Tenant-Code", "tenant-partner-a")
                        .content("""
                                {
                                  "assetName": "伙伴履约评估主题集",
                                  "ownerOrg": "星河数据服务商",
                                  "ownerType": "PARTNER",
                                  "tenantCode": "tenant-partner-a",
                                  "deliveryMode": "API",
                                  "consumerScope": "指定合作方",
                                  "description": "用于联合运营分析"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.publishStatus").value("DRAFT"))
                .andExpect(jsonPath("$.data.approvalStatus").value("PENDING_APPROVAL"));
    }

    @Test
    void shouldCreatePartnerInvitationInTenantScope() throws Exception {
        var token = login("employee.admin", "tenant-hq");
        mockMvc.perform(post("/api/partners/invitations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", "Bearer " + token)
                        .header("X-Tenant-Code", "tenant-hq")
                        .content("""
                                {
                                  "tenantCode": "tenant-hq",
                                  "orgName": "新合作伙伴",
                                  "contactName": "陈一帆",
                                  "contactEmail": "chenyifan@example.com",
                                  "role": "PARTNER_ADMIN"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.orgName").value("新合作伙伴"))
                .andExpect(jsonPath("$.data.invitationStatus").value("PENDING"));
    }

    @Test
    void shouldApproveAssetReview() throws Exception {
        var partnerToken = login("partner.publisher", "tenant-partner-a");
        var publishResult = mockMvc.perform(post("/api/assets/publish")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", "Bearer " + partnerToken)
                        .header("X-Tenant-Code", "tenant-partner-a")
                        .content("""
                                {
                                  "assetName": "审批联调资产",
                                  "ownerOrg": "星河数据服务商",
                                  "ownerType": "PARTNER",
                                  "tenantCode": "tenant-partner-a",
                                  "deliveryMode": "API",
                                  "consumerScope": "指定合作方",
                                  "description": "待审批"
                                }
                                """))
                .andReturn();

        var assetCode = readPath(publishResult.getResponse().getContentAsString(), "/data/assetCode");
        var reviewerToken = login("employee.admin", "tenant-hq");

        mockMvc.perform(post("/api/assets/" + assetCode + "/approve")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", "Bearer " + reviewerToken)
                        .header("X-Tenant-Code", "tenant-hq")
                        .content("""
                                {
                                  "reviewer": "平台运营",
                                  "comment": "审批通过"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.data.assetCode").value(assetCode))
                .andExpect(jsonPath("$.data.data.approvalStatus").value("APPROVED"))
                .andExpect(jsonPath("$.data.data.publishStatus").value("PUBLISHED"));
    }

    @Test
    void shouldAcceptPartnerInvitation() throws Exception {
        var token = login("employee.admin", "tenant-hq");
        var invitationResponse = mockMvc.perform(post("/api/partners/invitations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", "Bearer " + token)
                        .header("X-Tenant-Code", "tenant-hq")
                        .content("""
                                {
                                  "tenantCode": "tenant-hq",
                                  "orgName": "沿海制造伙伴",
                                  "contactName": "韩川",
                                  "contactEmail": "hanchuan@example.com",
                                  "role": "PARTNER_ADMIN"
                                }
                                """))
                .andReturn()
                .getResponse()
                .getContentAsString();

        var invitationCode = readPath(invitationResponse, "/data/invitationCode");

        mockMvc.perform(post("/api/partners/invitations/" + invitationCode + "/accept")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", "Bearer " + token)
                        .header("X-Tenant-Code", "tenant-hq")
                        .content("""
                                {
                                  "reviewer": "平台管理员",
                                  "comment": "接受邀请"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.invitationCode").value(invitationCode))
                .andExpect(jsonPath("$.data.invitationStatus").value("ACCEPTED"));
    }

    @Test
    void shouldCreateAccessRequest() throws Exception {
        var token = login("employee.user", "tenant-research");
        mockMvc.perform(post("/api/access-requests")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", "Bearer " + token)
                        .header("X-Tenant-Code", "tenant-research")
                        .content("""
                                {
                                  "assetName": "工业设备运行画像",
                                  "applicant": "高岚",
                                  "applicantOrg": "研究院",
                                  "usagePurpose": "产线波动机理研究"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.assetName").value("工业设备运行画像"))
                .andExpect(jsonPath("$.data.approvalStatus").value("UNDER_REVIEW"));
    }

    @Test
    void shouldRejectUnknownTenant() throws Exception {
        var token = login("employee.admin", "tenant-hq");
        mockMvc.perform(get("/api/partners")
                        .header("Authorization", "Bearer " + token)
                        .header("X-Tenant-Code", "tenant-missing"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("BAD_REQUEST"));
    }

    @Test
    void shouldReturnAuditEventsInTenantScope() throws Exception {
        var token = login("partner.publisher", "tenant-partner-a");
        mockMvc.perform(get("/api/audit-events")
                        .header("Authorization", "Bearer " + token)
                        .header("X-Tenant-Code", "tenant-partner-a"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.tenant.tenantCode").value("tenant-partner-a"))
                .andExpect(jsonPath("$.data.data[0].tenantCode").value("tenant-partner-a"));
    }

    private String login(String username, String tenantCode) throws Exception {
        var result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "username": "%s",
                                  "password": "mock-password",
                                  "tenantCode": "%s"
                                }
                                """.formatted(username, tenantCode)))
                .andReturn()
                .getResponse()
                .getContentAsString();
        return readPath(result, "/data/accessToken");
    }

    private String readPath(String json, String pointer) throws Exception {
        JsonNode node = objectMapper.readTree(json).at(pointer);
        return node.isMissingNode() || node.isNull() ? "" : node.asText();
    }
}
