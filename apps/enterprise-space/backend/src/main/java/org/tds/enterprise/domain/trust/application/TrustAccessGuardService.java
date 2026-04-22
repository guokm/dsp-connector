package org.tds.enterprise.domain.trust.application;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.tds.enterprise.domain.audit.application.AuditTrailService;
import org.tds.enterprise.domain.partner.infrastructure.persistence.repository.PartnerRepository;
import org.tds.enterprise.domain.trust.contract.vo.TrustedAccessGrantVO;
import org.tds.enterprise.domain.trust.infrastructure.persistence.entity.StsAccessGrantEntity;
import org.tds.enterprise.domain.trust.infrastructure.persistence.entity.TrustedIdentityCredentialEntity;
import org.tds.enterprise.domain.trust.infrastructure.persistence.repository.TrustRepository;
import org.tds.enterprise.foundation.exception.BusinessException;
import org.tds.enterprise.foundation.exception.UnauthorizedException;
import org.tds.enterprise.foundation.tenant.TenantContext;

/**
 * 可信访问守卫。
 *
 * <p>业务链路在触达可信数据空间能力前，必须先确认伙伴机构具备有效 VC，
 * 并为本次访问生成 STS 授权台账。平台内部管理员走企业级信任旁路。</p>
 */
@Service
public class TrustAccessGuardService {
    private final PartnerRepository partnerRepository;
    private final TrustRepository trustRepository;
    private final AuditTrailService auditTrailService;

    public TrustAccessGuardService(
            PartnerRepository partnerRepository,
            TrustRepository trustRepository,
            AuditTrailService auditTrailService) {
        this.partnerRepository = partnerRepository;
        this.trustRepository = trustRepository;
        this.auditTrailService = auditTrailService;
    }

    public TrustedAccessGrantVO requireCurrentUserTrustedAccess(
            TenantContext context,
            String audience,
            String scope,
            String businessType,
            String businessId) {
        if (context == null || !context.authenticated()) {
            throw new UnauthorizedException("当前会话已失效，请重新登录");
        }
        if (!"PARTNER".equalsIgnoreCase(context.userType())) {
            return bypass(audience, scope, "企业内部身份由统一 IAM 信任域承接");
        }
        return requirePartnerTrustedAccess(context.orgId(), audience, scope, businessType, businessId, context.displayName());
    }

    public TrustedAccessGrantVO requirePartnerTrustedAccess(
            String partnerOrgId,
            String audience,
            String scope,
            String businessType,
            String businessId,
            String operatorName) {
        if (!StringUtils.hasText(partnerOrgId)) {
            return bypass(audience, scope, "非伙伴机构业务，不需要伙伴 VC 凭证");
        }
        var organization = partnerRepository.findOrganization(partnerOrgId).orElse(null);
        if (organization == null) {
            return bypass(audience, scope, "当前业务主体不是伙伴机构");
        }
        if (!StringUtils.hasText(organization.getDid())) {
            throw new BusinessException("伙伴机构尚未注册 DID，不能访问可信数据空间能力");
        }
        if (!isIdentitySynced(organization.getIdentityStatus())) {
            throw new BusinessException("伙伴机构可信身份尚未同步完成，不能访问可信数据空间能力");
        }
        var credential = trustRepository.findLatestUsableCredential(partnerOrgId)
                .orElseThrow(() -> new BusinessException("伙伴机构没有可用 VC 凭证，不能访问可信数据空间能力"));
        validateCredential(credential);
        var grant = saveGrant(partnerOrgId, audience, scope, credential);
        auditTrailService.recordOperation(
                "TRUST_ACCESS",
                StringUtils.hasText(businessId) ? businessId : grant.getGrantId(),
                "签发 STS 访问授权",
                StringUtils.hasText(operatorName) ? operatorName : "系统",
                "SUCCESS",
                "伙伴机构 %s 使用凭证 %s 获得 %s 授权。".formatted(partnerOrgId, credential.getCredentialId(), audience));
        return new TrustedAccessGrantVO(
                true,
                true,
                partnerOrgId,
                credential.getCredentialId(),
                grant.getGrantId(),
                credential.getDid(),
                audience,
                scope,
                "可信身份校验通过，已生成 STS 授权");
    }

    private StsAccessGrantEntity saveGrant(
            String partnerOrgId,
            String audience,
            String scope,
            TrustedIdentityCredentialEntity credential) {
        var issuedAt = LocalDateTime.now();
        var tokenHash = sha256(UUID.randomUUID().toString() + credential.getCredentialId() + issuedAt);
        var entity = new StsAccessGrantEntity();
        entity.setGrantId("sts-" + UUID.randomUUID().toString().substring(0, 8));
        entity.setPartnerOrgId(partnerOrgId);
        entity.setCredentialId(credential.getCredentialId());
        entity.setSubjectDid(credential.getDid());
        entity.setAudience(audience);
        entity.setScope(scope);
        entity.setTokenHash(tokenHash);
        entity.setTokenFingerprint(tokenHash.substring(0, 12));
        entity.setStatus("ACTIVE");
        entity.setIssuedAt(issuedAt);
        entity.setExpiresAt(issuedAt.plusMinutes(30));
        trustRepository.saveStsGrant(entity);
        return entity;
    }

    private void validateCredential(TrustedIdentityCredentialEntity credential) {
        if (!isStatusUsable(credential.getCredentialStatus())) {
            throw new BusinessException("VC 凭证状态不可用：" + credential.getCredentialStatus());
        }
        if (StringUtils.hasText(credential.getRevokedAt())) {
            throw new BusinessException("VC 凭证已撤销，不能访问可信数据空间能力");
        }
        if (isVerifyInvalid(credential.getVerifyStatus())) {
            throw new BusinessException("VC 凭证校验状态不可用：" + credential.getVerifyStatus());
        }
        if (isExpired(credential.getExpirationDate())) {
            throw new BusinessException("VC 凭证已过期，不能访问可信数据空间能力");
        }
    }

    private boolean isIdentitySynced(String status) {
        return "SYNCED".equalsIgnoreCase(status) || "ACTIVE".equalsIgnoreCase(status) || "READY".equalsIgnoreCase(status);
    }

    private boolean isStatusUsable(String status) {
        return "ACTIVE".equalsIgnoreCase(status)
                || "VALID".equalsIgnoreCase(status)
                || "SYNCED".equalsIgnoreCase(status)
                || "ISSUED".equalsIgnoreCase(status);
    }

    private boolean isVerifyInvalid(String status) {
        return "INVALID".equalsIgnoreCase(status) || "REVOKED".equalsIgnoreCase(status) || "LOCAL_INVALID".equalsIgnoreCase(status);
    }

    private boolean isExpired(String expirationDate) {
        if (!StringUtils.hasText(expirationDate)) {
            return false;
        }
        try {
            return LocalDateTime.parse(expirationDate).isBefore(LocalDateTime.now());
        } catch (DateTimeParseException exception) {
            return false;
        }
    }

    private TrustedAccessGrantVO bypass(String audience, String scope, String message) {
        return new TrustedAccessGrantVO(false, true, null, null, null, null, audience, scope, message);
    }

    private String sha256(String value) {
        try {
            var digest = MessageDigest.getInstance("SHA-256");
            var bytes = digest.digest(value.getBytes(StandardCharsets.UTF_8));
            var builder = new StringBuilder();
            for (byte item : bytes) {
                builder.append(String.format("%02x", item));
            }
            return builder.toString();
        } catch (Exception exception) {
            throw new BusinessException("STS 授权指纹生成失败：" + exception.getMessage());
        }
    }
}
