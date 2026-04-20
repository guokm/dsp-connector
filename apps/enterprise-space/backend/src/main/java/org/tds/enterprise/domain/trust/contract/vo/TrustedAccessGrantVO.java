package org.tds.enterprise.domain.trust.contract.vo;

/**
 * 可信访问授权结果。
 */
public record TrustedAccessGrantVO(
        boolean required,
        boolean granted,
        String partnerOrgId,
        String credentialId,
        String stsGrantId,
        String subjectDid,
        String audience,
        String scope,
        String message) {
}
