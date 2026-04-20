package org.tds.enterprise.domain.tenant.contract.vo;

/**
 * 身份源视图对象。
 */
public record IdentitySourceVO(
        String idpCode,
        String tenantId,
        String displayName,
        String idpType,
        String loginMode,
        Boolean enabledFlag,
        String configurationSummary) {
}
