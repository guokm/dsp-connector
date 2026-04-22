package org.tds.enterprise.domain.trust.contract.dto;

/**
 * 伙伴机构页签内发起的 VC 凭证签发请求。
 */
public record PartnerCredentialIssueRequestDTO(
        String credentialId,
        String credentialType,
        String vcFormat,
        String issuerDid,
        String expirationDate,
        String claimSummary) {
}
