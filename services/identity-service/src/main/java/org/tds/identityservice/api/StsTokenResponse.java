package org.tds.identityservice.api;

public record StsTokenResponse(
        String grantId,
        String accessToken,
        String tokenFingerprint,
        String tokenType,
        String credentialId,
        String subjectDid,
        String partnerOrgId,
        String audience,
        String scope,
        String businessRefType,
        String businessRefId,
        String issuedAt,
        String expiresAt) {
}
