package org.tds.enterprise.domain.contract;

public record PublishAssetResponse(
        String assetCode,
        String publishStatus,
        String approvalStatus,
        String integrationStatus,
        String message,
        String integratedAssetId
) {
}
