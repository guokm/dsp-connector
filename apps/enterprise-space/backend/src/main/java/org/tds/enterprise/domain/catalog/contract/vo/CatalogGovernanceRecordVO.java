package org.tds.enterprise.domain.catalog.contract.vo;

/**
 * 目录治理动作记录。
 */
public record CatalogGovernanceRecordVO(
        String recordId,
        String assetId,
        String assetName,
        String operation,
        String fromStatus,
        String toStatus,
        String reason,
        String operator,
        String operatedAt) {
}
