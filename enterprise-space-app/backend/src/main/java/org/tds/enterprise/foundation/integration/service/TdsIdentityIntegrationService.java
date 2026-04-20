package org.tds.enterprise.foundation.integration.service;

import java.time.LocalDateTime;
import java.util.Map;
import org.springframework.stereotype.Service;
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

    public TdsIdentityIntegrationService(
            TdsIdentityClient identityClient,
            TdsIntegrationProperties integrationProperties,
            TdsRequestContextBuilder requestContextBuilder,
            IntegrationAuditLogger auditLogger) {
        this.identityClient = identityClient;
        this.integrationProperties = integrationProperties;
        this.requestContextBuilder = requestContextBuilder;
        this.auditLogger = auditLogger;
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
                    Boolean.TRUE,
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
            var result = new PartnerIdentitySyncResult(
                    participantId,
                    did,
                    profile == null || profile.status() == null ? "SYNCED" : profile.status(),
                    registerResponse == null || registerResponse.document() == null ? null : registerResponse.document().credentialId(),
                    registerResponse == null || registerResponse.document() == null ? null : registerResponse.document().issuerDid(),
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
}
