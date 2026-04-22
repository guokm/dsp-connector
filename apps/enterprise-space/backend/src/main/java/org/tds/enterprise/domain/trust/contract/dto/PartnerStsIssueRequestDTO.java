package org.tds.enterprise.domain.trust.contract.dto;

/**
 * 伙伴机构页签内发起的 STS 访问授权签发请求。
 */
public record PartnerStsIssueRequestDTO(
        String credentialId,
        String audience,
        String scope,
        Integer ttlMinutes) {
}
