package org.tds.enterprise.domain.workflow.contract.vo;

/**
 * 审批动作记录视图对象。
 */
public record WorkflowActionRecordVO(
        String actionId,
        String instanceId,
        String taskId,
        String actionType,
        String operatorName,
        String actionComment,
        String targetAssignee,
        String createdAt) {
}
