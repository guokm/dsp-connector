package org.tds.enterprise.domain.contract;

public record AssetSummary(
        String assetCode,
        String assetName,
        String ownerOrg,
        String assetType,
        String publishStatus,
        String consumerScope,
        String deliveryMode,
        String updatedAt
) {
}
