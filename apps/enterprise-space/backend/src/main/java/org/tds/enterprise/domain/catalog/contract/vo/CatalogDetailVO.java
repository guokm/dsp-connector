package org.tds.enterprise.domain.catalog.contract.vo;

import java.util.List;

/**
 * 目录详情聚合视图。
 */
public record CatalogDetailVO(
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
        String lastGovernedBy,
        String lastGovernedAt,
        String description,
        String updatedAt,
        List<CatalogFieldVO> fields,
        List<CatalogPolicyViewVO> policyViews) {
}
