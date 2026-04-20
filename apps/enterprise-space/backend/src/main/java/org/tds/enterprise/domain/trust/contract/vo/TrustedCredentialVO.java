package org.tds.enterprise.domain.trust.contract.vo;

/**
 * 可信身份凭证视图。
 */
public record TrustedCredentialVO(
        String credentialId,
        String identityId,
        String partnerOrgId,
        String participantId,
        String did,
        String issuerDid,
        String issuerName,
        String credentialType,
        String vcFormat,
        String credentialStatus,
        String credentialHash,
        String issuedAt,
        String expirationDate,
        String revokedAt,
        String revocationReason,
        String verifyStatus,
        String lastVerifiedAt,
        String rawSummary,
        String updatedAt) {
}
