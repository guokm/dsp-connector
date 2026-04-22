package org.tds.enterprise.domain.trust.contract.dto;

/**
 * 伙伴机构页签内发起的 VC 凭证撤销请求。
 */
public record PartnerCredentialRevokeRequestDTO(
        String credentialId,
        String reason) {
}
