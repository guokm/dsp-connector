package org.tds.enterprise.domain.trust.application;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.tds.enterprise.domain.partner.infrastructure.persistence.repository.PartnerRepository;
import org.tds.enterprise.domain.trust.contract.dto.StsTokenIssueDTO;
import org.tds.enterprise.domain.trust.contract.dto.TrustedCredentialIssueDTO;
import org.tds.enterprise.domain.trust.contract.dto.TrustedCredentialRevokeDTO;
import org.tds.enterprise.domain.trust.contract.dto.TrustedIssuerSaveDTO;
import org.tds.enterprise.domain.trust.contract.vo.IdentityIssuerStatusVO;
import org.tds.enterprise.domain.trust.contract.vo.StsTokenVO;
import org.tds.enterprise.domain.trust.infrastructure.persistence.entity.StsAccessGrantEntity;
import org.tds.enterprise.domain.trust.infrastructure.persistence.entity.TrustedIdentityCredentialEntity;
import org.tds.enterprise.domain.trust.infrastructure.persistence.entity.TrustedIssuerEntity;
import org.tds.enterprise.domain.trust.infrastructure.persistence.repository.TrustRepository;
import org.tds.enterprise.foundation.contract.dto.PageQueryDTO;
import org.tds.enterprise.foundation.exception.BusinessException;
import org.tds.enterprise.foundation.integration.client.TdsIdentityClient;
import org.tds.enterprise.foundation.integration.config.TdsIntegrationProperties;
import org.tds.enterprise.foundation.integration.context.TdsRequestContextBuilder;
import org.tds.enterprise.foundation.integration.log.IntegrationAuditLogger;
import org.tds.enterprise.foundation.integration.log.IntegrationAuditRecord;
import org.tds.sdk.TdsTypedSpaceClient;

/**
 * 可信身份管理服务。
 */
@Service
public class TrustManagementService {
    private final TrustRepository trustRepository;
    private final PartnerRepository partnerRepository;
    private final TdsIdentityClient identityClient;
    private final TdsIntegrationProperties integrationProperties;
    private final TdsRequestContextBuilder requestContextBuilder;
    private final IntegrationAuditLogger auditLogger;

    public TrustManagementService(
            TrustRepository trustRepository,
            PartnerRepository partnerRepository,
            TdsIdentityClient identityClient,
            TdsIntegrationProperties integrationProperties,
            TdsRequestContextBuilder requestContextBuilder,
            IntegrationAuditLogger auditLogger) {
        this.trustRepository = trustRepository;
        this.partnerRepository = partnerRepository;
        this.identityClient = identityClient;
        this.integrationProperties = integrationProperties;
        this.requestContextBuilder = requestContextBuilder;
        this.auditLogger = auditLogger;
    }

    public IdentityIssuerStatusVO refreshIssuerStatus() {
        var context = requestContextBuilder.buildCurrent();
        var start = System.currentTimeMillis();
        try {
            var status = identityClient.getIssuerStatus();
            var issuer = new TrustedIssuerEntity();
            issuer.setIssuerDid(resolveText(status.issuerDid(), integrationProperties.getConnectorDid()));
            issuer.setIssuerName(resolveText(status.issuerName(), "TDS Identity Issuer"));
            issuer.setTrustStatus(Boolean.TRUE.equals(status.ready()) ? "TRUSTED" : "OBSERVING");
            issuer.setSupportedCredentialTypes(status.supportedCredentialTypes() == null ? null : String.join(",", status.supportedCredentialTypes()));
            issuer.setLastCheckStatus(Boolean.TRUE.equals(status.ready()) ? "READY" : "NOT_READY");
            issuer.setLastCheckMessage(resolveText(status.message(), status.lastError()));
            issuer.setLastCheckedAt(LocalDateTime.now());
            issuer.setUpdatedAt(LocalDateTime.now());
            trustRepository.upsertIssuer(issuer);
            logIntegration(context.requestId(), context.tenantId(), context.orgId(), context.userId(),
                    "TRUST_ISSUER", issuer.getIssuerDid(), "refreshIssuerStatus",
                    "issuerDid=%s".formatted(issuer.getIssuerDid()), "ready=%s".formatted(status.ready()), true, null, start);
            return toIssuerStatusVO(status, null);
        } catch (RuntimeException exception) {
            var issuer = new TrustedIssuerEntity();
            issuer.setIssuerDid(integrationProperties.getConnectorDid());
            issuer.setIssuerName("TDS Identity Issuer");
            issuer.setTrustStatus("OBSERVING");
            issuer.setLastCheckStatus("UNAVAILABLE");
            issuer.setLastCheckMessage(exception.getMessage());
            issuer.setLastCheckedAt(LocalDateTime.now());
            issuer.setUpdatedAt(LocalDateTime.now());
            trustRepository.upsertIssuer(issuer);
            logIntegration(context.requestId(), context.tenantId(), context.orgId(), context.userId(),
                    "TRUST_ISSUER", issuer.getIssuerDid(), "refreshIssuerStatus",
                    "issuerDid=%s".formatted(issuer.getIssuerDid()), null, false, exception.getMessage(), start);
            return new IdentityIssuerStatusVO(
                    "tds-identity-issuer",
                    false,
                    false,
                    integrationProperties.getConnectorDid(),
                    "TDS Identity Issuer",
                    "LOCAL_FALLBACK",
                    List.of(),
                    List.of(),
                    "底座身份签发服务暂不可用，已记录本地观测状态",
                    exception.getMessage());
        }
    }

    public Object listIssuers(PageQueryDTO queryDTO) {
        return trustRepository.pageIssuers(queryDTO);
    }

    public Object saveIssuer(TrustedIssuerSaveDTO command) {
        return trustRepository.saveIssuer(command);
    }

    public Object listCredentials(PageQueryDTO queryDTO) {
        return trustRepository.pageCredentials(queryDTO);
    }

    public Object issueCredential(TrustedCredentialIssueDTO command) {
        var organization = partnerRepository.findOrganization(command.partnerOrgId())
                .orElseThrow(() -> new BusinessException("未找到伙伴机构"));
        var context = requestContextBuilder.buildCurrent();
        var start = System.currentTimeMillis();
        var credentialId = resolveText(command.credentialId(), "vc-" + UUID.randomUUID().toString().substring(0, 8));
        var identityId = "identity-" + command.partnerOrgId();
        var participantId = resolveText(organization.getParticipantId(), "participant-" + command.partnerOrgId());
        var did = resolveText(organization.getDid(), "did:tds:" + command.partnerOrgId());
        var issuerDid = resolveText(command.issuerDid(), integrationProperties.getConnectorDid());
        var credentialType = resolveText(command.credentialType(), "PartnerOrganizationCredential");
        var vcFormat = resolveText(command.vcFormat(), "JWT_VC");
        var expirationDate = resolveText(command.expirationDate(), LocalDateTime.now().plusYears(1).toString());
        try {
            var remote = identityClient.issueCredential(new TdsTypedSpaceClient.IdentityCredentialIssueRequest(
                    credentialId,
                    identityId,
                    participantId,
                    did,
                    credentialType,
                    vcFormat,
                    issuerDid,
                    expirationDate,
                    buildAdditionalClaims(command.partnerOrgId(), command.claimSummary())));
            var entity = fromRemoteCredential(remote, command.partnerOrgId(), "ISSUED_FROM_TDS");
            trustRepository.upsertCredential(entity);
            trustRepository.updatePartnerCertificationCredential(command.partnerOrgId(), entity.getCredentialId(), entity.getIssuerDid());
            logIntegration(context.requestId(), context.tenantId(), context.orgId(), context.userId(),
                    "TRUST_CREDENTIAL", credentialId, "issueCredential",
                    "partnerOrgId=%s,did=%s".formatted(command.partnerOrgId(), did),
                    "credentialStatus=%s".formatted(entity.getCredentialStatus()), true, null, start);
            return trustRepository.findCredentialEntity(entity.getCredentialId()).map(trustRepository::upsertCredential).orElseGet(() -> trustRepository.upsertCredential(entity));
        } catch (RuntimeException exception) {
            var entity = new TrustedIdentityCredentialEntity();
            entity.setCredentialId(credentialId);
            entity.setIdentityId(identityId);
            entity.setPartnerOrgId(command.partnerOrgId());
            entity.setParticipantId(participantId);
            entity.setDid(did);
            entity.setIssuerDid(issuerDid);
            entity.setIssuerName("TDS Identity Issuer");
            entity.setCredentialType(credentialType);
            entity.setVcFormat(vcFormat);
            entity.setCredentialStatus("ISSUE_FAILED");
            entity.setExpirationDate(expirationDate);
            entity.setVerifyStatus("UNVERIFIED");
            entity.setRawSummary("底座签发失败：" + exception.getMessage());
            entity.setUpdatedAt(LocalDateTime.now());
            logIntegration(context.requestId(), context.tenantId(), context.orgId(), context.userId(),
                    "TRUST_CREDENTIAL", credentialId, "issueCredential",
                    "partnerOrgId=%s,did=%s".formatted(command.partnerOrgId(), did), null, false, exception.getMessage(), start);
            return trustRepository.upsertCredential(entity);
        }
    }

    public Object verifyCredential(String credentialId) {
        var local = trustRepository.findCredentialEntity(credentialId)
                .orElseThrow(() -> new BusinessException("未找到可信身份凭证"));
        var context = requestContextBuilder.buildCurrent();
        var start = System.currentTimeMillis();
        try {
            var remote = identityClient.getCredential(credentialId);
            var entity = fromRemoteCredential(remote, local.getPartnerOrgId(), "VERIFIED_FROM_TDS");
            entity.setVerifyStatus(isRemoteCredentialActive(remote) ? "VALID" : "INVALID");
            entity.setLastVerifiedAt(LocalDateTime.now());
            logIntegration(context.requestId(), context.tenantId(), context.orgId(), context.userId(),
                    "TRUST_CREDENTIAL", credentialId, "verifyCredential",
                    "credentialId=%s".formatted(credentialId), "verifyStatus=%s".formatted(entity.getVerifyStatus()), true, null, start);
            return trustRepository.upsertCredential(entity);
        } catch (RuntimeException exception) {
            local.setVerifyStatus(isLocalCredentialUsable(local) ? "LOCAL_VALID" : "LOCAL_INVALID");
            local.setLastVerifiedAt(LocalDateTime.now());
            local.setRawSummary("底座校验失败，已执行本地状态校验：" + exception.getMessage());
            local.setUpdatedAt(LocalDateTime.now());
            logIntegration(context.requestId(), context.tenantId(), context.orgId(), context.userId(),
                    "TRUST_CREDENTIAL", credentialId, "verifyCredential",
                    "credentialId=%s".formatted(credentialId), local.getVerifyStatus(), false, exception.getMessage(), start);
            return trustRepository.upsertCredential(local);
        }
    }

    public Object revokeCredential(TrustedCredentialRevokeDTO command) {
        var local = trustRepository.findCredentialEntity(command.credentialId())
                .orElseThrow(() -> new BusinessException("未找到可信身份凭证"));
        var context = requestContextBuilder.buildCurrent();
        var start = System.currentTimeMillis();
        try {
            var remote = identityClient.revokeCredential(command.credentialId(), new TdsTypedSpaceClient.IdentityCredentialRevokeRequest(command.reason()));
            var entity = fromRemoteCredential(remote, local.getPartnerOrgId(), "REVOKED_FROM_TDS");
            entity.setVerifyStatus("REVOKED");
            entity.setLastVerifiedAt(LocalDateTime.now());
            logIntegration(context.requestId(), context.tenantId(), context.orgId(), context.userId(),
                    "TRUST_CREDENTIAL", command.credentialId(), "revokeCredential",
                    "credentialId=%s".formatted(command.credentialId()), "credentialStatus=%s".formatted(entity.getCredentialStatus()), true, null, start);
            return trustRepository.upsertCredential(entity);
        } catch (RuntimeException exception) {
            local.setCredentialStatus("REVOKED_LOCAL");
            local.setRevokedAt(LocalDateTime.now().toString());
            local.setRevocationReason(command.reason());
            local.setVerifyStatus("LOCAL_REVOKED");
            local.setLastVerifiedAt(LocalDateTime.now());
            local.setRawSummary("底座撤销失败，本地先执行撤销保护：" + exception.getMessage());
            local.setUpdatedAt(LocalDateTime.now());
            logIntegration(context.requestId(), context.tenantId(), context.orgId(), context.userId(),
                    "TRUST_CREDENTIAL", command.credentialId(), "revokeCredential",
                    "credentialId=%s".formatted(command.credentialId()), local.getCredentialStatus(), false, exception.getMessage(), start);
            return trustRepository.upsertCredential(local);
        }
    }

    public Object listStsGrants(PageQueryDTO queryDTO) {
        return trustRepository.pageStsGrants(queryDTO);
    }

    public StsTokenVO issueStsToken(StsTokenIssueDTO command) {
        var credential = StringUtils.hasText(command.credentialId())
                ? trustRepository.findCredentialEntity(command.credentialId()).orElseThrow(() -> new BusinessException("未找到可信身份凭证"))
                : trustRepository.findLatestUsableCredential(command.partnerOrgId()).orElseThrow(() -> new BusinessException("当前伙伴机构没有可用可信身份凭证"));
        if (!isLocalCredentialUsable(credential)) {
            throw new BusinessException("当前可信身份凭证不可用于签发 STS 票据");
        }
        var context = requestContextBuilder.buildCurrent();
        var start = System.currentTimeMillis();
        TdsTypedSpaceClient.StsTokenResponse remote;
        try {
            remote = identityClient.issueStsToken(new TdsTypedSpaceClient.StsTokenIssueRequest(
                    null,
                    credential.getCredentialId(),
                    credential.getParticipantId(),
                    credential.getDid(),
                    command.partnerOrgId(),
                    command.partnerOrgId(),
                    context.userId(),
                    context.orgId(),
                    command.audience(),
                    resolveText(command.scope(), "tds:read"),
                    command.ttlMinutes(),
                    "ENTERPRISE_TRUST_STS",
                    command.partnerOrgId(),
                    buildStsIssueMetadata(context.requestId(), command.partnerOrgId(), credential.getCredentialId())));
        } catch (RuntimeException exception) {
            logIntegration(context.requestId(), context.tenantId(), context.orgId(), context.userId(),
                    "TRUST_STS", command.partnerOrgId(), "issueStsToken",
                    "partnerOrgId=%s,credentialId=%s,audience=%s".formatted(command.partnerOrgId(), credential.getCredentialId(), command.audience()),
                    null, false, exception.getMessage(), start);
            throw new BusinessException("底座身份服务签发 STS 失败：" + exception.getMessage());
        }

        var issuedAt = parseTdsTime(remote.issuedAt(), LocalDateTime.now());
        var expiresAt = parseTdsTime(remote.expiresAt(),
                issuedAt.plusMinutes(command.ttlMinutes() == null || command.ttlMinutes() <= 0 ? 60 : command.ttlMinutes()));
        var tokenHash = sha256(remote.accessToken());
        var entity = new StsAccessGrantEntity();
        entity.setGrantId(remote.grantId());
        entity.setPartnerOrgId(resolveText(remote.partnerOrgId(), command.partnerOrgId()));
        entity.setCredentialId(resolveText(remote.credentialId(), credential.getCredentialId()));
        entity.setSubjectDid(resolveText(remote.subjectDid(), credential.getDid()));
        entity.setAudience(resolveText(remote.audience(), command.audience()));
        entity.setScope(resolveText(remote.scope(), resolveText(command.scope(), "tds:read")));
        entity.setTokenHash(tokenHash);
        entity.setTokenFingerprint(resolveText(remote.tokenFingerprint(), tokenHash.substring(0, 12)));
        entity.setDcpProofId("dcp-" + sha256(credential.getCredentialId() + ":" + entity.getGrantId()).substring(0, 12));
        entity.setDcpProofStatus("BOUND");
        entity.setDcpProofSummary("credential=%s;subjectDid=%s;audience=%s;authority=identity-service".formatted(
                entity.getCredentialId(), entity.getSubjectDid(), entity.getAudience()));
        entity.setStatus("ACTIVE");
        entity.setIssuedAt(issuedAt);
        entity.setExpiresAt(expiresAt);
        trustRepository.saveStsGrant(entity);
        logIntegration(context.requestId(), context.tenantId(), context.orgId(), context.userId(),
                "TRUST_STS", entity.getGrantId(), "issueStsToken",
                "partnerOrgId=%s,credentialId=%s,audience=%s".formatted(command.partnerOrgId(), credential.getCredentialId(), command.audience()),
                "grantId=%s,expiresAt=%s".formatted(entity.getGrantId(), remote.expiresAt()), true, null, start);
        return new StsTokenVO(
                entity.getGrantId(),
                remote.accessToken(),
                entity.getTokenFingerprint(),
                resolveText(remote.tokenType(), "Bearer"),
                entity.getAudience(),
                entity.getScope(),
                resolveText(remote.issuedAt(), issuedAt.toString()),
                resolveText(remote.expiresAt(), expiresAt.toString()));
    }

    private TrustedIdentityCredentialEntity fromRemoteCredential(
            TdsTypedSpaceClient.IdentityCredentialRecord record,
            String partnerOrgId,
            String rawSummary) {
        var entity = new TrustedIdentityCredentialEntity();
        entity.setCredentialId(record.credentialId());
        entity.setIdentityId(record.identityId());
        entity.setPartnerOrgId(partnerOrgId);
        entity.setParticipantId(record.participantId());
        entity.setDid(record.did());
        entity.setIssuerDid(record.issuerDid());
        entity.setIssuerName(record.issuerName());
        entity.setCredentialType(record.credentialType());
        entity.setVcFormat(record.vcFormat());
        entity.setCredentialStatus(resolveText(record.credentialStatus(), "ACTIVE"));
        entity.setCredentialHash(record.credentialHash());
        entity.setIssuedAt(record.issuedAt());
        entity.setExpirationDate(record.expirationDate());
        entity.setRevokedAt(record.revokedAt());
        entity.setRevocationReason(record.revocationReason());
        entity.setVerifyStatus("UNVERIFIED");
        entity.setRawSummary(rawSummary);
        entity.setUpdatedAt(LocalDateTime.now());
        return entity;
    }

    private IdentityIssuerStatusVO toIssuerStatusVO(TdsTypedSpaceClient.IdentityIssuerStatusResponse status, String lastError) {
        return new IdentityIssuerStatusVO(
                status.service(),
                status.enabled(),
                status.ready(),
                status.issuerDid(),
                status.issuerName(),
                status.protocolMode(),
                status.supportedFormats(),
                status.supportedCredentialTypes(),
                status.message(),
                resolveText(lastError, status.lastError()));
    }

    private Map<String, Object> buildAdditionalClaims(String partnerOrgId, String claimSummary) {
        var claims = new LinkedHashMap<String, Object>();
        claims.put("partnerOrgId", partnerOrgId);
        claims.put("source", "enterprise-space-app");
        claims.put("issuedBy", "enterprise-trust-center");
        if (StringUtils.hasText(claimSummary)) {
            claims.put("claimSummary", claimSummary);
        }
        return claims;
    }

    private Map<String, Object> buildStsIssueMetadata(String requestId, String partnerOrgId, String credentialId) {
        var metadata = new LinkedHashMap<String, Object>();
        metadata.put("source", "enterprise-space-app");
        metadata.put("issuedBy", "enterprise-trust-center");
        metadata.put("partnerOrgId", partnerOrgId);
        metadata.put("credentialId", credentialId);
        if (StringUtils.hasText(requestId)) {
            metadata.put("requestId", requestId);
        }
        return metadata;
    }

    private boolean isRemoteCredentialActive(TdsTypedSpaceClient.IdentityCredentialRecord record) {
        return record != null && isStatusUsable(record.credentialStatus()) && !StringUtils.hasText(record.revokedAt());
    }

    private boolean isLocalCredentialUsable(TrustedIdentityCredentialEntity credential) {
        return credential != null && isStatusUsable(credential.getCredentialStatus()) && !StringUtils.hasText(credential.getRevokedAt());
    }

    private boolean isStatusUsable(String status) {
        return !StringUtils.hasText(status)
                || "ACTIVE".equalsIgnoreCase(status)
                || "VALID".equalsIgnoreCase(status)
                || "SYNCED".equalsIgnoreCase(status)
                || "ISSUED".equalsIgnoreCase(status);
    }

    private String resolveText(String value, String fallback) {
        return StringUtils.hasText(value) ? value : fallback;
    }

    private LocalDateTime parseTdsTime(String value, LocalDateTime fallback) {
        if (!StringUtils.hasText(value)) {
            return fallback;
        }
        try {
            return Instant.parse(value).atZone(ZoneId.systemDefault()).toLocalDateTime();
        } catch (RuntimeException ignored) {
            try {
                return LocalDateTime.parse(value);
            } catch (RuntimeException ignoredAgain) {
                return fallback;
            }
        }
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
            throw new BusinessException("STS 票据指纹生成失败：" + exception.getMessage());
        }
    }

    private void logIntegration(
            String requestId,
            String tenantId,
            String orgId,
            String userId,
            String businessType,
            String businessId,
            String operationName,
            String requestSummary,
            String responseSummary,
            boolean success,
            String errorMessage,
            long start) {
        auditLogger.log(new IntegrationAuditRecord(
                requestId,
                tenantId,
                orgId,
                userId,
                businessType,
                businessId,
                "TDS",
                operationName,
                requestSummary,
                responseSummary,
                success,
                errorMessage,
                System.currentTimeMillis() - start));
    }
}
