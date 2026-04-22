package org.tds.enterprise.foundation.integration.service;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.tds.enterprise.domain.trust.infrastructure.persistence.entity.TrustedIdentityCredentialEntity;
import org.tds.enterprise.domain.trust.infrastructure.persistence.repository.TrustRepository;
import org.tds.enterprise.foundation.integration.client.TdsIdentityClient;
import org.tds.enterprise.foundation.integration.config.TdsIntegrationProperties;
import org.tds.enterprise.foundation.integration.context.TdsRequestContextBuilder;
import org.tds.enterprise.foundation.integration.log.IntegrationAuditLogger;
import org.tds.enterprise.foundation.integration.log.IntegrationAuditRecord;
import org.tds.sdk.TdsTypedSpaceClient;

/**
 * 伙伴可信身份对接服务。
 */
@Service
public class TdsIdentityIntegrationService {
    private final TdsIdentityClient identityClient;
    private final TdsIntegrationProperties integrationProperties;
    private final TdsRequestContextBuilder requestContextBuilder;
    private final IntegrationAuditLogger auditLogger;
    private final TrustRepository trustRepository;

    public TdsIdentityIntegrationService(
            TdsIdentityClient identityClient,
            TdsIntegrationProperties integrationProperties,
            TdsRequestContextBuilder requestContextBuilder,
            IntegrationAuditLogger auditLogger,
            TrustRepository trustRepository) {
        this.identityClient = identityClient;
        this.integrationProperties = integrationProperties;
        this.requestContextBuilder = requestContextBuilder;
        this.auditLogger = auditLogger;
        this.trustRepository = trustRepository;
    }

    public PartnerIdentitySyncResult registerPartnerIdentity(
            String partnerOrgId,
            String organizationName,
            String creditCode,
            String legalPerson) {
        var context = requestContextBuilder.buildCurrent();
        var start = System.currentTimeMillis();
        var participantId = "participant-" + partnerOrgId;
        var did = "did:tds:" + partnerOrgId;
        var identityFields = Map.<String, Object>of(
                "creditCode", creditCode,
                "legalPerson", legalPerson,
                "source", "enterprise-space-app");
        try {
            var registerResponse = identityClient.registerDid(new TdsTypedSpaceClient.DidRegistrationRequest(
                    did,
                    participantId,
                    organizationName,
                    partnerOrgId,
                    organizationName,
                    "PARTNER_ORGANIZATION",
                    null,
                    integrationProperties.getConnectorAddress(),
                    integrationProperties.getConnectorDid(),
                    "enterprise",
                    identityFields,
                    Boolean.FALSE,
                    LocalDateTime.now().toString(),
                    LocalDateTime.now().toString(),
                    Boolean.TRUE));
            var profile = identityClient.upsertIdentityProfile(new TdsTypedSpaceClient.IdentityProfileRequest(
                    "identity-" + partnerOrgId,
                    participantId,
                    did,
                    organizationName,
                    partnerOrgId,
                    organizationName,
                    "PARTNER_ORGANIZATION",
                    integrationProperties.getConnectorAddress(),
                    registerResponse == null || registerResponse.document() == null ? null : registerResponse.document().issuerDid(),
                    "ACTIVE",
                    identityFields));
            var credential = identityClient.issueCredential(new TdsTypedSpaceClient.IdentityCredentialIssueRequest(
                    "vc-" + UUID.randomUUID().toString().substring(0, 8),
                    "identity-" + partnerOrgId,
                    participantId,
                    did,
                    "PartnerOrganizationCredential",
                    "JSON_LD_VC",
                    resolveText(registerResponse == null || registerResponse.document() == null ? null : registerResponse.document().issuerDid(),
                            integrationProperties.getConnectorDid()),
                    LocalDateTime.now().plusYears(1).toString(),
                    Map.of(
                            "partnerOrgId", partnerOrgId,
                            "creditCode", creditCode,
                            "legalPerson", legalPerson,
                            "source", "enterprise-certification")));
            if (credential == null || !StringUtils.hasText(credential.credentialId())) {
                throw new IllegalStateException("身份服务未返回可用 VC 凭证编号");
            }
            trustRepository.upsertCredential(toTrustedCredential(credential, partnerOrgId));
            var result = new PartnerIdentitySyncResult(
                    participantId,
                    did,
                    profile == null || profile.status() == null ? "SYNCED" : profile.status(),
                    credential.credentialId(),
                    credential.issuerDid(),
                    null);
            auditLogger.log(new IntegrationAuditRecord(
                    context.requestId(),
                    context.tenantId(),
                    context.orgId(),
                    context.userId(),
                    "PARTNER_IDENTITY",
                    partnerOrgId,
                    "TDS",
                    "registerPartnerIdentity",
                    "participantId=%s,did=%s".formatted(participantId, did),
                    "identityStatus=%s,credentialId=%s".formatted(result.identityStatus(), result.credentialId()),
                    true,
                    null,
                    System.currentTimeMillis() - start));
            return result;
        } catch (RuntimeException exception) {
            auditLogger.log(new IntegrationAuditRecord(
                    context.requestId(),
                    context.tenantId(),
                    context.orgId(),
                    context.userId(),
                    "PARTNER_IDENTITY",
                    partnerOrgId,
                    "TDS",
                    "registerPartnerIdentity",
                    "participantId=%s,did=%s".formatted(participantId, did),
                    null,
                    false,
                    exception.getMessage(),
                    System.currentTimeMillis() - start));
            return new PartnerIdentitySyncResult(participantId, did, "FAILED", null, null, exception.getMessage());
        }
    }

    private TrustedIdentityCredentialEntity toTrustedCredential(
            TdsTypedSpaceClient.IdentityCredentialRecord record,
            String partnerOrgId) {
        var entity = new TrustedIdentityCredentialEntity();
        entity.setCredentialId(record.credentialId());
        entity.setIdentityId(record.identityId());
        entity.setPartnerOrgId(partnerOrgId);
        entity.setParticipantId(record.participantId());
        entity.setDid(record.did());
        entity.setIssuerDid(record.issuerDid());
        entity.setIssuerName(record.issuerName());
        entity.setCredentialType(resolveText(record.credentialType(), "PartnerOrganizationCredential"));
        entity.setVcFormat(resolveText(record.vcFormat(), "JSON_LD_VC"));
        entity.setCredentialStatus(resolveText(record.credentialStatus(), "ISSUED"));
        entity.setCredentialHash(record.credentialHash());
        entity.setIssuedAt(record.issuedAt());
        entity.setExpirationDate(record.expirationDate());
        entity.setRevokedAt(record.revokedAt());
        entity.setRevocationReason(record.revocationReason());
        entity.setVerifyStatus("UNVERIFIED");
        entity.setRawSummary("CERTIFICATION_AUTO_ISSUED");
        entity.setUpdatedAt(LocalDateTime.now());
        return entity;
    }

    private String resolveText(String value, String fallback) {
        return StringUtils.hasText(value) ? value : fallback;
    }
}
