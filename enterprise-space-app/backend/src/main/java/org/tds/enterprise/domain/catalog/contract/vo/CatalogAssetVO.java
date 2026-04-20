package org.tds.enterprise.domain.catalog.contract.vo;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 目录资产对象。
 */
@Schema(description = "目录资产信息")
public record CatalogAssetVO(
        String assetId,
        String assetName,
        String themeDomain,
        String providerName,
        String ownerDepartment,
        String sensitivityLevel,
        String status,
        String applyStatus,
        String governanceStatus,
        String governanceMessage,
        String maskingStrategy,
        Boolean watermarkEnabled,
        String lineageSummary,
        String qualityRuleSummary,
        String qualityStatus,
        Integer qualityScore,
        String qualityCheckedAt,
        String description,
        String updatedAt) {
}
