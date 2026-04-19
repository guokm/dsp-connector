package org.tds.enterprise.domain.contract;

public record TenantAwareResponse<T>(
        TenantContextSummary tenant,
        T data
) {
}
