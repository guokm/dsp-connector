package org.tds.enterprise.domain.catalog.contract.dto;

import java.util.List;

/**
 * 目录资产同步命令。
 */
public record CatalogAssetSyncDTO(
        String assetId,
        String assetName,
        String themeDomain,
        String providerName,
        String sensitivityLevel,
        String status,
        String description,
        List<CatalogFieldSyncDTO> fields,
        List<CatalogPolicySyncDTO> policies) {
}
