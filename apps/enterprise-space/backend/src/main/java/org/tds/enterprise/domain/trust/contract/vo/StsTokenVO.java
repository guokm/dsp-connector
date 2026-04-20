package org.tds.enterprise.domain.trust.contract.vo;

/**
 * STS 访问票据签发结果。
 */
public record StsTokenVO(
        String grantId,
        String accessToken,
        String tokenFingerprint,
        String tokenType,
        String audience,
        String scope,
        String issuedAt,
        String expiresAt) {
}
