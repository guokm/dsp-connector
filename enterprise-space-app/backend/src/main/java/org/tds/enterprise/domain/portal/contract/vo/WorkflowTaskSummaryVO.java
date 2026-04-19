package org.tds.enterprise.domain.portal.contract.vo;

/**
 * 审批待办摘要。
 */
public record WorkflowTaskSummaryVO(
        String taskId,
        String orderNo,
        String assetName,
        String stage,
        String assignee,
        String priority,
        String createdAt) {
}
