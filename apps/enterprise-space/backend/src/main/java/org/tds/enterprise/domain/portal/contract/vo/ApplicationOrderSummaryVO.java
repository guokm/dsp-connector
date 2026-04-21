package org.tds.enterprise.domain.portal.contract.vo;

/**
 * 数据申请单摘要。
 */
public record ApplicationOrderSummaryVO(
        String applicationOrderNo,
        String assetId,
        String assetName,
        String applicant,
        String approvalStatus,
        String executionStatus,
        String updatedAt) {
}
