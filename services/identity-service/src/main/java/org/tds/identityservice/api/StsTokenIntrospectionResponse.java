package org.tds.identityservice.api;

import java.util.Map;

public record StsTokenIntrospectionResponse(
        boolean active,
        String reason,
        String grantId,
        String tokenType,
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
        String businessRefType,
        String businessRefId,
        String issuedAt,
        String expiresAt,
        String status,
        Map<String, Object> metadata) {
}
