package org.tds.enterprise.domain.contract;

public record TenantContextSummary(
        String tenantCode,
        String tenantName,
        String identitySource,
        String scope
) {
}
