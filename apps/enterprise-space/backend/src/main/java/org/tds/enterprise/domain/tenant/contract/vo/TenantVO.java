package org.tds.enterprise.domain.tenant.contract.vo;

/**
 * 租户视图对象。
 */
public record TenantVO(
        String tenantId,
        String tenantCode,
        String tenantName,
        String status,
        String contactName,
        String contactPhone,
        String description) {
}
