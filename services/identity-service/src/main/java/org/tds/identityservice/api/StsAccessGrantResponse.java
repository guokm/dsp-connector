package org.tds.identityservice.api;

import java.util.Map;

public record StsAccessGrantResponse(
        String grantId,
        String credentialId,
        String identityId,
        String participantId,
        String subjectDid,
        String issuerDid,
        String partnerOrgId,
        String subjectOrgId,
        String requesterUserId,
        String requesterOrgId,
        String audience,
        String scope,
        String tokenType,
        String tokenFingerprint,
        String businessRefType,
        String businessRefId,
        String status,
        String issuedAt,
        String expiresAt,
        String revokedAt,
        String revocationReason,
        String createTime,
        String updateTime,
        Map<String, Object> metadata) {
}
