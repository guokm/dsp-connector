package org.tds.enterprise.domain.contract;

public record TdsIntegrationSummary(
        String integrationCode,
        String assetCode,
        String tenantCode,
        String integrationStatus,
        String integratedAssetId,
        String integratedPolicyId,
        String integratedContractId,
        String errorMessage,
        String updatedAt
) {
}
