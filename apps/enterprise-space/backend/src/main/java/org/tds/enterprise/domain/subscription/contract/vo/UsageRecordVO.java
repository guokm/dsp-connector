package org.tds.enterprise.domain.subscription.contract.vo;

/**
 * 使用记录视图对象。
 */
public record UsageRecordVO(
        String recordId,
        String businessType,
        String businessId,
        String assetName,
        String status,
        String summary,
        String updatedAt) {
}
