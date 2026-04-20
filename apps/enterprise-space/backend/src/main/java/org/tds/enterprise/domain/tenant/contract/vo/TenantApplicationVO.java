package org.tds.enterprise.domain.tenant.contract.vo;

/**
 * 租户应用绑定视图对象。
 */
public record TenantApplicationVO(
        String bindingId,
        String tenantId,
        String appCode,
        String appName,
        Boolean enabledFlag) {
}
