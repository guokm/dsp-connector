package org.tds.enterprise.domain.portal;

import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.tds.enterprise.domain.contract.AccessRequestSummary;
import org.tds.enterprise.domain.contract.AssetReviewSummary;
import org.tds.enterprise.domain.contract.AssetSummary;
import org.tds.enterprise.domain.contract.AuditEventSummary;
import org.tds.enterprise.domain.contract.PartnerInvitationSummary;
import org.tds.enterprise.domain.contract.PartnerSummary;
import org.tds.enterprise.domain.contract.TdsIntegrationSummary;
import org.tds.enterprise.domain.contract.TenantContextSummary;
import org.tds.enterprise.domain.contract.TenantSummary;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Repository
public class PortalRepository {

    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final JdbcTemplate jdbcTemplate;

    public PortalRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public long count(String sql) {
        Long count = jdbcTemplate.queryForObject(sql, Long.class);
        return count == null ? 0L : count;
    }

    public TenantContextSummary getTenantContext(String tenantCode) {
        return jdbcTemplate.queryForObject(
                "select tenant_code, tenant_name, identity_source, tenant_type from tenant_info where tenant_code = ?",
                (rs, rowNum) -> new TenantContextSummary(
                        rs.getString("tenant_code"),
                        rs.getString("tenant_name"),
                        rs.getString("identity_source"),
                        rs.getString("tenant_type")
                ),
                tenantCode
        );
    }

    public List<TenantSummary> getTenants() {
        return jdbcTemplate.query(
                "select tenant_code, tenant_name, tenant_type, identity_source, user_count, partner_org_count, active_application_count, status from tenant_info order by tenant_code",
                (rs, rowNum) -> new TenantSummary(
                        rs.getString("tenant_code"),
                        rs.getString("tenant_name"),
                        rs.getString("tenant_type"),
                        rs.getString("identity_source"),
                        rs.getInt("user_count"),
                        rs.getInt("partner_org_count"),
                        rs.getInt("active_application_count"),
                        rs.getString("status")
                )
        );
    }

    public List<PartnerSummary> getPartners(String tenantCode) {
        return jdbcTemplate.query(
                "select org_code, org_name, tenant_code, onboarding_stage, can_publish_asset, active_users, trusted_identity_status " +
                        "from partner_org_info where (? = 'tenant-hq' or tenant_code = ?) order by org_code",
                (rs, rowNum) -> new PartnerSummary(
                        rs.getString("org_code"),
                        rs.getString("org_name"),
                        rs.getString("tenant_code"),
                        rs.getString("onboarding_stage"),
                        rs.getBoolean("can_publish_asset"),
                        rs.getInt("active_users"),
                        rs.getString("trusted_identity_status")
                ),
                tenantCode,
                tenantCode
        );
    }

    public List<PartnerInvitationSummary> getInvitations(String tenantCode) {
        return jdbcTemplate.query(
                "select invitation_code, tenant_code, org_name, contact_name, contact_email, role_code, invitation_status, updated_at " +
                        "from partner_invitation where (? = 'tenant-hq' or tenant_code = ?) order by updated_at desc",
                (rs, rowNum) -> new PartnerInvitationSummary(
                        rs.getString("invitation_code"),
                        rs.getString("tenant_code"),
                        rs.getString("org_name"),
                        rs.getString("contact_name"),
                        rs.getString("contact_email"),
                        rs.getString("role_code"),
                        rs.getString("invitation_status"),
                        format(rs.getTimestamp("updated_at"))
                ),
                tenantCode,
                tenantCode
        );
    }

    public void insertInvitation(String invitationCode, String tenantCode, String orgName, String contactName, String contactEmail, String roleCode) {
        var now = Timestamp.valueOf(LocalDateTime.now());
        jdbcTemplate.update(
                "insert into partner_invitation(invitation_code, tenant_code, org_name, contact_name, contact_email, role_code, invitation_status, created_at, updated_at) " +
                        "values (?, ?, ?, ?, ?, ?, 'PENDING', ?, ?)",
                invitationCode, tenantCode, orgName, contactName, contactEmail, roleCode, now, now
        );
    }

    public InvitationRecord findInvitation(String invitationCode) {
        try {
            return jdbcTemplate.queryForObject(
                    "select invitation_code, tenant_code, org_name, contact_name, contact_email, role_code, invitation_status from partner_invitation where invitation_code = ?",
                    (rs, rowNum) -> new InvitationRecord(
                            rs.getString("invitation_code"),
                            rs.getString("tenant_code"),
                            rs.getString("org_name"),
                            rs.getString("contact_name"),
                            rs.getString("contact_email"),
                            rs.getString("role_code"),
                            rs.getString("invitation_status")
                    ),
                    invitationCode
            );
        } catch (EmptyResultDataAccessException exception) {
            return null;
        }
    }

    public void markInvitationAccepted(String invitationCode) {
        jdbcTemplate.update(
                "update partner_invitation set invitation_status = 'ACCEPTED', updated_at = ? where invitation_code = ?",
                Timestamp.valueOf(LocalDateTime.now()),
                invitationCode
        );
    }

    public void upsertPartnerFromInvitation(InvitationRecord invitation) {
        var now = Timestamp.valueOf(LocalDateTime.now());
        jdbcTemplate.update(
                "merge into partner_org_info key(org_code) values (?, ?, ?, ?, ?, ?, ?, ?, ?)",
                "partner-" + invitation.invitationCode(),
                invitation.tenantCode(),
                invitation.orgName(),
                "已完成入驻",
                "ACTIVE",
                true,
                1,
                now,
                now
        );
        refreshTenantPartnerCount(invitation.tenantCode());
    }

    public List<AssetSummary> getAssets(String tenantCode) {
        return jdbcTemplate.query(
                "select asset_code, asset_name, owner_org, asset_type, publish_status, consumer_scope, delivery_mode, updated_at " +
                        "from asset_publish_order where (? = 'tenant-hq' or tenant_code = ?) order by updated_at desc",
                (rs, rowNum) -> new AssetSummary(
                        rs.getString("asset_code"),
                        rs.getString("asset_name"),
                        rs.getString("owner_org"),
                        rs.getString("asset_type"),
                        rs.getString("publish_status"),
                        rs.getString("consumer_scope"),
                        rs.getString("delivery_mode"),
                        format(rs.getTimestamp("updated_at"))
                ),
                tenantCode,
                tenantCode
        );
    }

    public List<AssetReviewSummary> getAssetReviews(String tenantCode) {
        return jdbcTemplate.query(
                "select asset_code, asset_name, owner_org, tenant_code, publish_status, approval_status, delivery_mode, submitted_at, reviewer, review_comment " +
                        "from asset_publish_order where approval_status <> 'APPROVED' and (? = 'tenant-hq' or tenant_code = ?) order by submitted_at desc",
                (rs, rowNum) -> new AssetReviewSummary(
                        rs.getString("asset_code"),
                        rs.getString("asset_name"),
                        rs.getString("owner_org"),
                        rs.getString("tenant_code"),
                        rs.getString("publish_status"),
                        rs.getString("approval_status"),
                        rs.getString("delivery_mode"),
                        format(rs.getTimestamp("submitted_at")),
                        rs.getString("reviewer"),
                        rs.getString("review_comment")
                ),
                tenantCode,
                tenantCode
        );
    }

    public void insertAssetDraft(String assetCode, String tenantCode, String assetName, String assetType, String ownerOrg,
                                 String ownerType, String deliveryMode, String consumerScope, String description) {
        var now = Timestamp.valueOf(LocalDateTime.now());
        jdbcTemplate.update(
                "insert into asset_publish_order(asset_code, tenant_code, asset_name, asset_type, owner_org, owner_type, delivery_mode, consumer_scope, description, publish_status, approval_status, integration_status, reviewer, review_comment, submitted_at, updated_at) " +
                        "values (?, ?, ?, ?, ?, ?, ?, ?, ?, 'DRAFT', 'PENDING_APPROVAL', 'TDS_INTEGRATION_PENDING', ?, ?, ?, ?)",
                assetCode,
                tenantCode,
                assetName,
                assetType,
                ownerOrg,
                ownerType,
                deliveryMode,
                consumerScope,
                description,
                "系统待审",
                "待审批",
                now,
                now
        );
    }

    public AssetRecord findAsset(String assetCode) {
        try {
            return jdbcTemplate.queryForObject(
                    "select asset_code, tenant_code, asset_name, asset_type, owner_org, owner_type, delivery_mode, consumer_scope, description, publish_status, approval_status, integration_status, reviewer, review_comment " +
                            "from asset_publish_order where asset_code = ?",
                    (rs, rowNum) -> new AssetRecord(
                            rs.getString("asset_code"),
                            rs.getString("tenant_code"),
                            rs.getString("asset_name"),
                            rs.getString("asset_type"),
                            rs.getString("owner_org"),
                            rs.getString("owner_type"),
                            rs.getString("delivery_mode"),
                            rs.getString("consumer_scope"),
                            rs.getString("description"),
                            rs.getString("publish_status"),
                            rs.getString("approval_status"),
                            rs.getString("integration_status"),
                            rs.getString("reviewer"),
                            rs.getString("review_comment")
                    ),
                    assetCode
            );
        } catch (EmptyResultDataAccessException exception) {
            return null;
        }
    }

    public void updateAssetReview(String assetCode, String publishStatus, String approvalStatus, String integrationStatus, String reviewer, String comment) {
        jdbcTemplate.update(
                "update asset_publish_order set publish_status = ?, approval_status = ?, integration_status = ?, reviewer = ?, review_comment = ?, updated_at = ? where asset_code = ?",
                publishStatus,
                approvalStatus,
                integrationStatus,
                reviewer,
                comment,
                Timestamp.valueOf(LocalDateTime.now()),
                assetCode
        );
    }

    public List<AccessRequestSummary> getAccessRequests(String tenantCode) {
        return jdbcTemplate.query(
                "select request_code, asset_name, applicant, applicant_org, usage_purpose, approval_status, next_action, submitted_at " +
                        "from access_request_order where (? = 'tenant-hq' or tenant_code = ?) order by submitted_at desc",
                (rs, rowNum) -> new AccessRequestSummary(
                        rs.getString("request_code"),
                        rs.getString("asset_name"),
                        rs.getString("applicant"),
                        rs.getString("applicant_org"),
                        rs.getString("usage_purpose"),
                        rs.getString("approval_status"),
                        rs.getString("next_action"),
                        format(rs.getTimestamp("submitted_at"))
                ),
                tenantCode,
                tenantCode
        );
    }

    public void insertAccessRequest(String requestCode, String tenantCode, String assetName, String applicant, String applicantOrg, String usagePurpose) {
        var now = Timestamp.valueOf(LocalDateTime.now());
        jdbcTemplate.update(
                "insert into access_request_order(request_code, tenant_code, asset_name, applicant, applicant_org, usage_purpose, approval_status, next_action, submitted_at, updated_at) " +
                        "values (?, ?, ?, ?, ?, ?, 'UNDER_REVIEW', '部门审批人处理', ?, ?)",
                requestCode, tenantCode, assetName, applicant, applicantOrg, usagePurpose, now, now
        );
    }

    public List<AuditEventSummary> getAuditEvents(String tenantCode) {
        return jdbcTemplate.query(
                "select event_code, tenant_code, actor, action_name, target_type, target_code, result_status, event_time " +
                        "from audit_event where (? = 'tenant-hq' or tenant_code = ?) order by event_time desc",
                (rs, rowNum) -> new AuditEventSummary(
                        rs.getString("event_code"),
                        rs.getString("tenant_code"),
                        rs.getString("actor"),
                        rs.getString("action_name"),
                        rs.getString("target_type"),
                        rs.getString("target_code"),
                        rs.getString("result_status"),
                        format(rs.getTimestamp("event_time"))
                ),
                tenantCode,
                tenantCode
        );
    }

    public void insertAuditEvent(String eventCode, String tenantCode, String actor, String actionName, String targetType, String targetCode, String resultStatus) {
        jdbcTemplate.update(
                "insert into audit_event(event_code, tenant_code, actor, action_name, target_type, target_code, result_status, event_time) values (?, ?, ?, ?, ?, ?, ?, ?)",
                eventCode,
                tenantCode,
                actor,
                actionName,
                targetType,
                targetCode,
                resultStatus,
                Timestamp.valueOf(LocalDateTime.now())
        );
    }

    public void insertIntegrationLog(String integrationCode, String assetCode, String tenantCode, String status,
                                     String integratedAssetId, String integratedPolicyId, String integratedContractId,
                                     String errorMessage, String requestPayload, String responsePayload) {
        var now = Timestamp.valueOf(LocalDateTime.now());
        jdbcTemplate.update(
                "insert into tds_integration_log(integration_code, asset_code, tenant_code, integration_type, target_system, request_payload, response_payload, integration_status, error_message, integrated_asset_id, integrated_policy_id, integrated_contract_id, created_at, updated_at) " +
                        "values (?, ?, ?, 'ASSET_PUBLISH', 'TDS_BASE', ?, ?, ?, ?, ?, ?, ?, ?, ?)",
                integrationCode,
                assetCode,
                tenantCode,
                requestPayload,
                responsePayload,
                status,
                errorMessage,
                integratedAssetId,
                integratedPolicyId,
                integratedContractId,
                now,
                now
        );
    }

    public List<TdsIntegrationSummary> getIntegrationLogs(String tenantCode) {
        return jdbcTemplate.query(
                "select integration_code, asset_code, tenant_code, integration_status, integrated_asset_id, integrated_policy_id, integrated_contract_id, error_message, updated_at " +
                        "from tds_integration_log where (? = 'tenant-hq' or tenant_code = ?) order by updated_at desc",
                (rs, rowNum) -> new TdsIntegrationSummary(
                        rs.getString("integration_code"),
                        rs.getString("asset_code"),
                        rs.getString("tenant_code"),
                        rs.getString("integration_status"),
                        rs.getString("integrated_asset_id"),
                        rs.getString("integrated_policy_id"),
                        rs.getString("integrated_contract_id"),
                        rs.getString("error_message"),
                        format(rs.getTimestamp("updated_at"))
                ),
                tenantCode,
                tenantCode
        );
    }

    private void refreshTenantPartnerCount(String tenantCode) {
        jdbcTemplate.update(
                "update tenant_info set partner_org_count = (select count(*) from partner_org_info where tenant_code = ?), updated_at = ? where tenant_code = ?",
                tenantCode,
                Timestamp.valueOf(LocalDateTime.now()),
                tenantCode
        );
    }

    private String format(Timestamp timestamp) {
        return timestamp == null ? "" : TIME_FORMATTER.format(timestamp.toLocalDateTime());
    }

    record InvitationRecord(
            String invitationCode,
            String tenantCode,
            String orgName,
            String contactName,
            String contactEmail,
            String roleCode,
            String invitationStatus
    ) {
    }

    record AssetRecord(
            String assetCode,
            String tenantCode,
            String assetName,
            String assetType,
            String ownerOrg,
            String ownerType,
            String deliveryMode,
            String consumerScope,
            String description,
            String publishStatus,
            String approvalStatus,
            String integrationStatus,
            String reviewer,
            String reviewComment
    ) {
    }
}
