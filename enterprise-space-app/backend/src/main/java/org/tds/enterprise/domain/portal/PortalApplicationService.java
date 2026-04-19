package org.tds.enterprise.domain.portal;

import org.springframework.stereotype.Service;
import org.tds.enterprise.domain.contract.AccessRequestCreateRequest;
import org.tds.enterprise.domain.contract.AccessRequestSummary;
import org.tds.enterprise.domain.contract.ApprovalDecisionRequest;
import org.tds.enterprise.domain.contract.CapabilityGap;
import org.tds.enterprise.domain.contract.OverviewResponse;
import org.tds.enterprise.domain.contract.PartnerInvitationRequest;
import org.tds.enterprise.domain.contract.PartnerInvitationSummary;
import org.tds.enterprise.domain.contract.PublishAssetRequest;
import org.tds.enterprise.domain.contract.PublishAssetResponse;
import org.tds.enterprise.domain.contract.SummaryMetric;
import org.tds.enterprise.domain.contract.TenantAwareResponse;
import org.tds.enterprise.foundation.integration.TdsGatewayClient;
import org.tds.enterprise.foundation.security.PortalSessionContextHolder;
import org.tds.enterprise.foundation.security.TenantContextHolder;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class PortalApplicationService {

    private final PortalRepository portalRepository;
    private final TdsGatewayClient tdsGatewayClient;

    public PortalApplicationService(PortalRepository portalRepository, TdsGatewayClient tdsGatewayClient) {
        this.portalRepository = portalRepository;
        this.tdsGatewayClient = tdsGatewayClient;
    }

    public OverviewResponse getOverview() {
        long tenantCount = portalRepository.count("select count(*) from tenant_info");
        long partnerCount = portalRepository.count("select count(*) from partner_org_info");
        long draftAssets = portalRepository.count("select count(*) from asset_publish_order where publish_status <> 'PUBLISHED'");
        long auditCount = portalRepository.count("select count(*) from audit_event");

        return new OverviewResponse(
                List.of(
                        new SummaryMetric("tenants", "纳管租户", String.valueOf(tenantCount), "含总部、内部组织与外部伙伴租户"),
                        new SummaryMetric("identities", "统一身份源", "5", "SSO、OAuth2、OIDC、LDAP、Local Account"),
                        new SummaryMetric("partners", "外部伙伴组织", String.valueOf(partnerCount), "支持受邀入驻和资产发布"),
                        new SummaryMetric("draftAssets", "待审批资产", String.valueOf(draftAssets), "审批通过后直接触发 TDS 底座集成"),
                        new SummaryMetric("auditEvents", "审计事件", String.valueOf(auditCount), "关键身份、邀请、审批与集成动作已留痕")
                ),
                List.of("SSO", "OAuth2", "OIDC", "LDAP", "Local Account"),
                List.of("内部员工门户", "伙伴门户", "资产发布", "申请审批", "租户治理", "审计运营", "TDS 集成"),
                getCapabilityGaps()
        );
    }

    public TenantAwareResponse<List<?>> getTenants() {
        return new TenantAwareResponse<>(currentTenant(), portalRepository.getTenants());
    }

    public TenantAwareResponse<List<?>> getPartners() {
        return new TenantAwareResponse<>(currentTenant(), portalRepository.getPartners(currentTenantCode()));
    }

    public TenantAwareResponse<List<?>> getInvitations() {
        return new TenantAwareResponse<>(currentTenant(), portalRepository.getInvitations(currentTenantCode()));
    }

    public PartnerInvitationSummary invitePartner(PartnerInvitationRequest request) {
        requireRoles("PLATFORM_OPERATOR", "TENANT_ADMIN");
        var invitationCode = "invite-" + UUID.randomUUID().toString().substring(0, 8);
        portalRepository.insertInvitation(
                invitationCode,
                request.tenantCode(),
                request.orgName(),
                request.contactName(),
                request.contactEmail(),
                request.role()
        );
        recordAudit(request.tenantCode(), "PARTNER_INVITATION_CREATED", "PARTNER_INVITATION", invitationCode, "SUCCESS");
        return portalRepository.getInvitations(request.tenantCode()).stream()
                .filter(item -> invitationCode.equals(item.invitationCode()))
                .findFirst()
                .orElseThrow();
    }

    public PartnerInvitationSummary acceptInvitation(String invitationCode, ApprovalDecisionRequest request) {
        requireRoles("PLATFORM_OPERATOR", "TENANT_ADMIN");
        var invitation = portalRepository.findInvitation(invitationCode);
        if (invitation == null) {
            throw new IllegalArgumentException("unknown invitationCode: " + invitationCode);
        }
        portalRepository.markInvitationAccepted(invitationCode);
        portalRepository.upsertPartnerFromInvitation(invitation);
        recordAudit(invitation.tenantCode(), request.reviewer(), "PARTNER_INVITATION_ACCEPTED", "PARTNER_INVITATION", invitationCode, "SUCCESS");
        return portalRepository.getInvitations(invitation.tenantCode()).stream()
                .filter(item -> invitationCode.equals(item.invitationCode()))
                .findFirst()
                .orElseThrow();
    }

    public TenantAwareResponse<List<?>> getAssets() {
        return new TenantAwareResponse<>(currentTenant(), portalRepository.getAssets(currentTenantCode()));
    }

    public PublishAssetResponse publishAsset(PublishAssetRequest request) {
        requireRoles("PARTNER_PUBLISHER", "INTERNAL_PUBLISHER", "PLATFORM_OPERATOR");
        var assetCode = "asset-" + UUID.randomUUID().toString().substring(0, 6);
        var assetType = request.deliveryMode().contains("SQL") ? "主题数据集" : "结构化数据";
        portalRepository.insertAssetDraft(
                assetCode,
                request.tenantCode(),
                request.assetName(),
                assetType,
                request.ownerOrg(),
                request.ownerType(),
                request.deliveryMode(),
                request.consumerScope(),
                request.description()
        );
        recordAudit(request.tenantCode(), "ASSET_DRAFT_CREATED", "ASSET", assetCode, "SUCCESS");
        return new PublishAssetResponse(assetCode, "DRAFT", "PENDING_APPROVAL", "TDS_INTEGRATION_PENDING", "资产草稿已创建，等待审批", null);
    }

    public TenantAwareResponse<List<?>> getAssetReviews() {
        return new TenantAwareResponse<>(currentTenant(), portalRepository.getAssetReviews(currentTenantCode()));
    }

    public TenantAwareResponse<Object> approveAsset(String assetCode, ApprovalDecisionRequest request) {
        requireRoles("ASSET_REVIEWER", "PLATFORM_OPERATOR");
        var asset = requiredAsset(assetCode);
        var integrationResult = tdsGatewayClient.publishApprovedAsset(
                asset.assetCode(),
                asset.assetName(),
                asset.assetType(),
                asset.ownerOrg(),
                asset.deliveryMode(),
                asset.consumerScope(),
                asset.description()
        );
        var integrationStatus = String.valueOf(integrationResult.get("integrationStatus"));
        portalRepository.updateAssetReview(
                assetCode,
                "PUBLISHED",
                "APPROVED",
                integrationStatus,
                request.reviewer(),
                request.comment()
        );
        portalRepository.insertIntegrationLog(
                "itg-" + UUID.randomUUID().toString().substring(0, 8),
                assetCode,
                asset.tenantCode(),
                integrationStatus,
                stringValue(integrationResult.get("assetId")),
                stringValue(integrationResult.get("policyId")),
                stringValue(integrationResult.get("contractDefinitionId")),
                integrationStatus.contains("FAILED") ? stringValue(integrationResult.get("message")) : "",
                "{\"assetCode\":\"" + assetCode + "\"}",
                integrationResult.toString()
        );
        recordAudit(asset.tenantCode(), request.reviewer(), "ASSET_APPROVED", "ASSET", assetCode, "SUCCESS");
        Object data = portalRepository.getAssetReviews(currentTenantCode()).stream()
                .filter(item -> item.assetCode().equals(assetCode))
                .findFirst()
                .map(item -> (Object) item)
                .orElseGet(() -> Map.of(
                        "assetCode", assetCode,
                        "approvalStatus", "APPROVED",
                        "publishStatus", "PUBLISHED"
                ));
        return new TenantAwareResponse<>(currentTenant(), data);
    }

    public TenantAwareResponse<Object> rejectAsset(String assetCode, ApprovalDecisionRequest request) {
        requireRoles("ASSET_REVIEWER", "PLATFORM_OPERATOR");
        var asset = requiredAsset(assetCode);
        portalRepository.updateAssetReview(assetCode, "REJECTED", "REJECTED", "SKIPPED", request.reviewer(), request.comment());
        recordAudit(asset.tenantCode(), request.reviewer(), "ASSET_REJECTED", "ASSET", assetCode, "SUCCESS");
        return new TenantAwareResponse<>(
                currentTenant(),
                Map.of(
                        "assetCode", assetCode,
                        "approvalStatus", "REJECTED",
                        "publishStatus", "REJECTED"
                )
        );
    }

    public TenantAwareResponse<List<?>> getAccessRequests() {
        return new TenantAwareResponse<>(currentTenant(), portalRepository.getAccessRequests(currentTenantCode()));
    }

    public AccessRequestSummary createAccessRequest(AccessRequestCreateRequest request) {
        requireRoles("ACCESS_REQUESTOR", "EMPLOYEE_USER", "PLATFORM_OPERATOR");
        var requestCode = "req-" + UUID.randomUUID().toString().substring(0, 6);
        portalRepository.insertAccessRequest(
                requestCode,
                currentTenantCode(),
                request.assetName(),
                request.applicant(),
                request.applicantOrg(),
                request.usagePurpose()
        );
        recordAudit(currentTenantCode(), request.applicant(), "ACCESS_REQUEST_CREATED", "ACCESS_REQUEST", requestCode, "SUCCESS");
        return portalRepository.getAccessRequests(currentTenantCode()).stream()
                .filter(item -> requestCode.equals(item.requestCode()))
                .findFirst()
                .orElseThrow();
    }

    public TenantAwareResponse<List<?>> getAuditEvents() {
        return new TenantAwareResponse<>(currentTenant(), portalRepository.getAuditEvents(currentTenantCode()));
    }

    public TenantAwareResponse<List<?>> getIntegrationLogs() {
        return new TenantAwareResponse<>(currentTenant(), portalRepository.getIntegrationLogs(currentTenantCode()));
    }

    public List<String> getFunctionalChecks() {
        return List.of(
                "统一返回体已切换为 code/message/data/requestId",
                "身份中心支持 SSO/OAuth2/OIDC/LDAP/Local Account 配置建模",
                "登录已切换为用户、租户成员关系和会话令牌模型",
                "多租户请求必须携带会话令牌和租户上下文",
                "外部伙伴可登录、受邀入驻并发布资产草稿",
                "资产审批通过后会尝试调用 TDS 管理口注册资产、策略和合同定义",
                "关键动作会写入审计事件和 TDS 集成日志",
                "前端页面已按 pages/layout/api/stores 结构重组"
        );
    }

    public List<CapabilityGap> getCapabilityGaps() {
        return List.of(
                new CapabilityGap("通知发送", "应用层", "暂未纳入本轮实现", "接邮件或短信网关，补齐伙伴邀请与审批通知"),
                new CapabilityGap("工作流引擎", "流程层", "暂未纳入本轮实现", "接可配置工作流引擎替换当前简化审批流")
        );
    }

    public String getTodayTag() {
        return LocalDate.now().toString();
    }

    private void recordAudit(String tenantCode, String actionName, String targetType, String targetCode, String resultStatus) {
        recordAudit(tenantCode, "系统", actionName, targetType, targetCode, resultStatus);
    }

    private void recordAudit(String tenantCode, String actor, String actionName, String targetType, String targetCode, String resultStatus) {
        portalRepository.insertAuditEvent(
                "evt-" + UUID.randomUUID().toString().substring(0, 8),
                tenantCode,
                actor,
                actionName,
                targetType,
                targetCode,
                resultStatus
        );
    }

    private String currentTenantCode() {
        var tenantCode = TenantContextHolder.getTenantCode();
        return tenantCode == null || tenantCode.isBlank() ? "tenant-hq" : tenantCode;
    }

    private org.tds.enterprise.domain.contract.TenantContextSummary currentTenant() {
        return portalRepository.getTenantContext(currentTenantCode());
    }

    private PortalRepository.AssetRecord requiredAsset(String assetCode) {
        var asset = portalRepository.findAsset(assetCode);
        if (asset == null) {
            throw new IllegalArgumentException("unknown assetCode: " + assetCode);
        }
        return asset;
    }

    private void requireRoles(String... roles) {
        var principal = PortalSessionContextHolder.getRequired();
        if (!principal.hasAnyRole(roles)) {
            throw new SecurityException("current session does not have required roles");
        }
    }

    private String stringValue(Object value) {
        return value == null ? null : String.valueOf(value);
    }
}
