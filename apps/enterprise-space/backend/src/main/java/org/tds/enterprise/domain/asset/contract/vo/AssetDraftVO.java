package org.tds.enterprise.domain.asset.contract.vo;

/**
 * 资产草稿视图对象。
 */
public record AssetDraftVO(
        String draftId,
        String tenantId,
        String assetName,
        String themeDomain,
        String description,
        String deliveryMode,
        String ownerName,
        String status,
        String creator,
        int fieldCount,
        String updatedAt) {
}
