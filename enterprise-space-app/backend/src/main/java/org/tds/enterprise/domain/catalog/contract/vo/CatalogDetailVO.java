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
        String sensitivityLevel,
        String status,
        String description,
        String updatedAt,
        List<CatalogFieldVO> fields,
        List<CatalogPolicyViewVO> policyViews) {
}
