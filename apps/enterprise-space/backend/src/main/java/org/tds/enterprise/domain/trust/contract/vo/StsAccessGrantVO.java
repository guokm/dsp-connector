package org.tds.enterprise.domain.trust.contract.vo;

/**
 * STS 访问授权视图。
 */
public record StsAccessGrantVO(
        String grantId,
        String partnerOrgId,
        String credentialId,
        String subjectDid,
        String audience,
        String scope,
        String tokenFingerprint,
        String dcpProofId,
        String dcpProofStatus,
        String dcpProofSummary,
        String status,
        String issuedAt,
        String expiresAt) {
}
