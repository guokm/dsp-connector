package org.tds.enterprise.domain.trust.contract.vo;

/**
 * 可信签发方视图。
 */
public record TrustedIssuerVO(
        String issuerId,
        String issuerDid,
        String issuerName,
        String trustStatus,
        String supportedCredentialTypes,
        String lastCheckStatus,
        String lastCheckMessage,
        String lastCheckedAt,
        String updatedAt) {
}
