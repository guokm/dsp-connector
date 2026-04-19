package org.tds.enterprise.domain.portal.contract.vo;

/**
 * 资产发布单摘要。
 */
public record AssetPublishSummaryVO(
        String publishOrderNo,
        String assetName,
        String submitter,
        String status,
        String publishStatus,
        String updatedAt) {
}
