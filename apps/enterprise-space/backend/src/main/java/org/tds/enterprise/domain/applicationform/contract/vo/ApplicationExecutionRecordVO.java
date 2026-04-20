package org.tds.enterprise.domain.applicationform.contract.vo;

/**
 * 申请执行记录视图对象。
 */
public record ApplicationExecutionRecordVO(
        String executionId,
        String applicationOrderNo,
        String executionType,
        String status,
        String receiptSummary,
        String errorMessage,
        String lastSyncAt,
        String updatedAt) {
}
