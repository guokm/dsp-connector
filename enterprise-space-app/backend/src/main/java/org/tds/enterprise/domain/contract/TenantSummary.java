package org.tds.enterprise.domain.contract;

public record TenantSummary(
        String tenantCode,
        String tenantName,
        String type,
        String identitySource,
        int users,
        int partnerOrganizations,
        int activeApplications,
        String status
) {
}
