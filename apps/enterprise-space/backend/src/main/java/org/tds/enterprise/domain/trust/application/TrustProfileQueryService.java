package org.tds.enterprise.domain.trust.application;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.tds.enterprise.domain.audit.application.AuditTrailService;
import org.tds.enterprise.domain.partner.contract.vo.PartnerOrganizationVO;
import org.tds.enterprise.domain.partner.infrastructure.persistence.repository.PartnerRepository;
import org.tds.enterprise.domain.trust.contract.dto.PartnerCredentialIssueRequestDTO;
import org.tds.enterprise.domain.trust.contract.dto.PartnerCredentialRevokeRequestDTO;
import org.tds.enterprise.domain.trust.contract.dto.PartnerStsIssueRequestDTO;
import org.tds.enterprise.domain.trust.contract.dto.StsTokenIssueDTO;
import org.tds.enterprise.domain.trust.contract.dto.TrustedCredentialIssueDTO;
import org.tds.enterprise.domain.trust.contract.dto.TrustedCredentialRevokeDTO;
import org.tds.enterprise.domain.trust.contract.vo.IdentityWalletOperationVO;
import org.tds.enterprise.domain.trust.contract.vo.StsAccessGrantVO;
import org.tds.enterprise.domain.trust.contract.vo.StsTokenVO;
import org.tds.enterprise.domain.trust.contract.vo.TrustProfileVO;
import org.tds.enterprise.domain.trust.contract.vo.TrustedCredentialVO;
import org.tds.enterprise.domain.trust.infrastructure.persistence.repository.TrustRepository;
import org.tds.enterprise.domain.trust.infrastructure.persistence.repository.TrustSubjectProfileRepository;
import org.tds.enterprise.foundation.api.PageResult;
import org.tds.enterprise.foundation.contract.dto.PageQueryDTO;
import org.tds.enterprise.foundation.exception.BusinessException;
import org.tds.enterprise.foundation.exception.UnauthorizedException;
import org.tds.enterprise.foundation.tenant.TenantContext;
import org.tds.enterprise.foundation.tenant.TenantContextHolder;

/**
 * 用户侧可信身份聚合服务。
 */
@Service
public class TrustProfileQueryService {
    private static final int RECENT_GRANT_LIMIT = 8;

    private final PartnerRepository partnerRepository;
    private final TrustRepository trustRepository;
    private final TrustSubjectProfileRepository trustSubjectProfileRepository;
    private final TrustManagementService trustManagementService;
    private final AuditTrailService auditTrailService;

    public TrustProfileQueryService(
            PartnerRepository partnerRepository,
            TrustRepository trustRepository,
            TrustSubjectProfileRepository trustSubjectProfileRepository,
            TrustManagementService trustManagementService,
            AuditTrailService auditTrailService) {
        this.partnerRepository = partnerRepository;
        this.trustRepository = trustRepository;
        this.trustSubjectProfileRepository = trustSubjectProfileRepository;
        this.trustManagementService = trustManagementService;
        this.auditTrailService = auditTrailService;
    }

    public TrustProfileVO currentTrustProfile() {
        var context = requireAuthenticated();
        if ("PARTNER".equalsIgnoreCase(context.userType())) {
            return buildPartnerProfile(context, context.orgId());
        }
        return buildInternalProfile(context);
    }

    public TrustProfileVO refreshCurrentTrustProfile() {
        var context = requireAuthenticated();
        trustManagementService.refreshIssuerStatus();
        auditTrailService.recordOperation(
                "TRUST_PROFILE",
                resolveSubjectId(context),
                "刷新我的可信身份",
                context.displayName(),
                "SUCCESS",
                "可信身份聚合视图已刷新");
        return currentTrustProfile();
    }

    public TrustedCredentialVO verifyCurrentCredential(String credentialId) {
        var context = requireAuthenticated();
        var credential = trustRepository.findCredentialEntity(credentialId)
                .orElseThrow(() -> new BusinessException("未找到可信身份凭证"));
        assertCanViewPartnerOrg(context, credential.getPartnerOrgId());
        var result = trustManagementService.verifyCredential(credentialId);
        auditTrailService.recordOperation(
                "TRUST_CREDENTIAL",
                credentialId,
                "校验我的可信身份凭证",
                context.displayName(),
                "SUCCESS",
                "凭证 %s 已完成校验".formatted(credentialId));
        if (result instanceof TrustedCredentialVO trustedCredential) {
            return trustedCredential;
        }
        return trustRepository.findCredential(credentialId)
                .orElseThrow(() -> new BusinessException("未找到可信身份凭证"));
    }

    public IdentityWalletOperationVO requestCredentialRenewal(String credentialId) {
        var context = requireAuthenticated();
        var credential = trustRepository.findCredentialEntity(credentialId)
                .orElseThrow(() -> new BusinessException("未找到可信身份凭证"));
        assertCanViewPartnerOrg(context, credential.getPartnerOrgId());
        auditTrailService.recordOperation(
                "TRUST_CREDENTIAL",
                credentialId,
                "发起可信身份凭证续期",
                context.displayName(),
                "SUCCESS",
                "凭证 %s 已进入续期申请队列".formatted(credentialId));
        auditTrailService.notifyUser(
                "平台管理员",
                "可信身份凭证续期申请",
                "%s 发起了凭证 %s 的续期申请。".formatted(context.displayName(), credentialId));
        return operation("CREDENTIAL_RENEW_REQUEST", credentialId, "续期申请已提交，等待可信身份管理员处理");
    }

    public PageResult<StsAccessGrantVO> currentStsGrants(PageQueryDTO queryDTO) {
        var context = requireAuthenticated();
        if ("PARTNER".equalsIgnoreCase(context.userType())) {
            return trustRepository.pageStsGrantsByPartnerOrgId(context.orgId(), queryDTO);
        }
        return PageResult.of(List.of(), 0, resolvePageNo(queryDTO), resolvePageSize(queryDTO));
    }

    public TrustProfileVO partnerTrustProfile(String partnerOrgId) {
        var context = requireAuthenticated();
        assertCanViewPartnerOrg(context, partnerOrgId);
        return buildPartnerProfile(context, partnerOrgId);
    }

    public TrustProfileVO syncPartnerTrustProfile(String partnerOrgId) {
        var context = requireAuthenticated();
        assertCanViewPartnerOrg(context, partnerOrgId);
        trustManagementService.refreshIssuerStatus();
        auditTrailService.recordOperation(
                "PARTNER_TRUST_PROFILE",
                partnerOrgId,
                "同步伙伴可信身份",
                context.displayName(),
                "SUCCESS",
                "伙伴机构 %s 可信身份视图已刷新".formatted(partnerOrgId));
        return buildPartnerProfile(context, partnerOrgId);
    }

    public TrustProfileVO issuePartnerCredential(String partnerOrgId, PartnerCredentialIssueRequestDTO command) {
        var context = requireAuthenticated();
        assertCanViewPartnerOrg(context, partnerOrgId);
        var payload = command == null
                ? new PartnerCredentialIssueRequestDTO(null, null, null, null, null, null)
                : command;
        trustManagementService.issueCredential(new TrustedCredentialIssueDTO(
                payload.credentialId(),
                partnerOrgId,
                payload.credentialType(),
                payload.vcFormat(),
                payload.issuerDid(),
                payload.expirationDate(),
                payload.claimSummary()));
        auditTrailService.recordOperation(
                "PARTNER_TRUST_PROFILE",
                partnerOrgId,
                "签发伙伴可信身份凭证",
                context.displayName(),
                "SUCCESS",
                "伙伴机构 %s 已发起 VC 凭证签发".formatted(partnerOrgId));
        return buildPartnerProfile(context, partnerOrgId);
    }

    public TrustProfileVO verifyPartnerCredential(String partnerOrgId, String credentialId) {
        var context = requireAuthenticated();
        assertCanViewPartnerOrg(context, partnerOrgId);
        assertCredentialBelongsToPartner(partnerOrgId, credentialId);
        trustManagementService.verifyCredential(credentialId);
        auditTrailService.recordOperation(
                "PARTNER_TRUST_PROFILE",
                partnerOrgId,
                "校验伙伴可信身份凭证",
                context.displayName(),
                "SUCCESS",
                "伙伴机构 %s 的凭证 %s 已完成校验".formatted(partnerOrgId, credentialId));
        return buildPartnerProfile(context, partnerOrgId);
    }

    public TrustProfileVO revokePartnerCredential(String partnerOrgId, PartnerCredentialRevokeRequestDTO command) {
        var context = requireAuthenticated();
        assertCanViewPartnerOrg(context, partnerOrgId);
        var credentialId = command == null ? null : command.credentialId();
        if (!StringUtils.hasText(credentialId)) {
            throw new BusinessException("凭证编号不能为空");
        }
        assertCredentialBelongsToPartner(partnerOrgId, credentialId);
        var reason = StringUtils.hasText(command.reason()) ? command.reason() : "伙伴机构详情页撤销凭证";
        trustManagementService.revokeCredential(new TrustedCredentialRevokeDTO(credentialId, reason));
        auditTrailService.recordOperation(
                "PARTNER_TRUST_PROFILE",
                partnerOrgId,
                "撤销伙伴可信身份凭证",
                context.displayName(),
                "SUCCESS",
                "伙伴机构 %s 的凭证 %s 已撤销".formatted(partnerOrgId, credentialId));
        return buildPartnerProfile(context, partnerOrgId);
    }

    public StsTokenVO issuePartnerStsToken(String partnerOrgId, PartnerStsIssueRequestDTO command) {
        var context = requireAuthenticated();
        assertCanViewPartnerOrg(context, partnerOrgId);
        var payload = command == null
                ? new PartnerStsIssueRequestDTO(null, null, null, null)
                : command;
        var token = trustManagementService.issueStsToken(new StsTokenIssueDTO(
                partnerOrgId,
                payload.credentialId(),
                resolveText(payload.audience(), "tds-catalog-api"),
                resolveText(payload.scope(), "catalog:read application:create subscription:create exchange:start"),
                payload.ttlMinutes()));
        auditTrailService.recordOperation(
                "PARTNER_TRUST_PROFILE",
                partnerOrgId,
                "签发伙伴 STS 访问授权",
                context.displayName(),
                "SUCCESS",
                "伙伴机构 %s 已签发 STS 授权 %s".formatted(partnerOrgId, token.grantId()));
        return token;
    }

    private TrustProfileVO buildPartnerProfile(TenantContext context, String partnerOrgId) {
        var organization = partnerRepository.findOrganizationView(partnerOrgId)
                .orElseThrow(() -> new BusinessException("未找到伙伴机构"));
        var credentials = trustRepository.listCredentialsByPartnerOrgId(partnerOrgId);
        var latestCredential = credentials.stream()
                .filter(this::isUsableCredential)
                .findFirst()
                .orElse(credentials.isEmpty() ? null : credentials.get(0));
        var profile = new TrustProfileVO(
                "PARTNER_ORG",
                context.tenantId(),
                organization.partnerOrgId(),
                organization.name(),
                context.userId(),
                context.displayName(),
                organization.partnerOrgId(),
                organization.participantId(),
                organization.did(),
                organization.identityStatus(),
                organization.certificationStatus(),
                latestCredential == null ? organization.credentialId() : latestCredential.credentialId(),
                latestCredential == null ? organization.issuerDid() : latestCredential.issuerDid(),
                organization.walletUserId(),
                organization.walletStatus(),
                organization.settlementRatioBps(),
                organization.lastSyncTime(),
                "LOCAL_LEDGER",
                resolvePartnerStatusMessage(organization, latestCredential),
                credentials,
                trustRepository.listStsGrantsByPartnerOrgId(partnerOrgId, RECENT_GRANT_LIMIT));
        trustSubjectProfileRepository.upsertFromProfile(profile);
        return profile;
    }

    private TrustProfileVO buildInternalProfile(TenantContext context) {
        var profile = new TrustProfileVO(
                "INTERNAL_USER",
                context.tenantId(),
                context.orgId(),
                context.orgId(),
                context.userId(),
                context.displayName(),
                null,
                null,
                null,
                "IAM_TRUSTED",
                null,
                null,
                null,
                null,
                null,
                null,
                "-",
                "LOCAL_LEDGER",
                "企业内部用户由统一 IAM 信任域承接，伙伴 VC 凭证仅对伙伴机构展示。",
                List.of(),
                List.of());
        trustSubjectProfileRepository.upsertFromProfile(profile);
        return profile;
    }

    private String resolvePartnerStatusMessage(PartnerOrganizationVO organization, TrustedCredentialVO credential) {
        if (!StringUtils.hasText(organization.did())) {
            return "伙伴机构尚未同步 DID，请先完成认证或执行同步。";
        }
        if (credential == null) {
            return "伙伴机构已有 DID，但尚未发现本地 VC 凭证台账。";
        }
        if ("VALID".equalsIgnoreCase(credential.verifyStatus()) || "LOCAL_VALID".equalsIgnoreCase(credential.verifyStatus())) {
            return "可信身份凭证可用，已具备可信数据空间访问资格。";
        }
        return "可信身份凭证存在，但建议执行校验或续期检查。";
    }

    private boolean isUsableCredential(TrustedCredentialVO credential) {
        if (credential == null || !StringUtils.hasText(credential.credentialStatus())) {
            return false;
        }
        var status = credential.credentialStatus();
        return "ACTIVE".equalsIgnoreCase(status) || "VALID".equalsIgnoreCase(status) || "SYNCED".equalsIgnoreCase(status);
    }

    private TenantContext requireAuthenticated() {
        var context = TenantContextHolder.getOrDefault();
        if (!context.authenticated()) {
            throw new UnauthorizedException("当前会话已失效，请重新登录");
        }
        return context;
    }

    private void assertCanViewPartnerOrg(TenantContext context, String partnerOrgId) {
        if (!StringUtils.hasText(partnerOrgId)) {
            throw new BusinessException("伙伴机构编号不能为空");
        }
        if ("PARTNER".equalsIgnoreCase(context.userType()) && !partnerOrgId.equals(context.orgId())) {
            throw new BusinessException("无权查看其他伙伴机构的可信身份");
        }
    }

    private void assertCredentialBelongsToPartner(String partnerOrgId, String credentialId) {
        if (!StringUtils.hasText(credentialId)) {
            throw new BusinessException("凭证编号不能为空");
        }
        var credential = trustRepository.findCredentialEntity(credentialId)
                .orElseThrow(() -> new BusinessException("未找到可信身份凭证"));
        if (!partnerOrgId.equals(credential.getPartnerOrgId())) {
            throw new BusinessException("凭证不属于当前伙伴机构");
        }
    }

    private String resolveText(String value, String fallback) {
        return StringUtils.hasText(value) ? value : fallback;
    }

    private String resolveSubjectId(TenantContext context) {
        return "PARTNER".equalsIgnoreCase(context.userType()) ? context.orgId() : context.userId();
    }

    private IdentityWalletOperationVO operation(String operationType, String subjectId, String message) {
        return new IdentityWalletOperationVO(
                "op-" + UUID.randomUUID().toString().substring(0, 8),
                operationType,
                subjectId,
                "SUCCESS",
                message,
                LocalDateTime.now().toString());
    }

    private long resolvePageNo(PageQueryDTO queryDTO) {
        return queryDTO == null || queryDTO.pageNo() == null || queryDTO.pageNo() <= 0 ? 1 : queryDTO.pageNo();
    }

    private long resolvePageSize(PageQueryDTO queryDTO) {
        return queryDTO == null || queryDTO.pageSize() == null || queryDTO.pageSize() <= 0 ? 10 : queryDTO.pageSize();
    }
}
