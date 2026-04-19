package org.tds.enterprise.domain.workflow.contract.vo;

/**
 * 审批实例视图对象。
 */
public record WorkflowInstanceVO(
        String instanceId,
        String businessType,
        String businessId,
        String templateCode,
        String currentStage,
        String status,
        String initiator,
        String startedAt,
        String finishedAt) {
}
