package org.tds.enterprise.domain.applicationform.contract.vo;

import java.util.List;

/**
 * 申请详情视图对象。
 */
public record ApplicationDetailVO(
        String applicationOrderNo,
        String assetId,
        String assetName,
        String applicant,
        String approvalStatus,
        String executionStatus,
        String executionType,
        String negotiationId,
        String contractId,
        String transferId,
        String subscriptionTaskId,
        String subscriptionEndpointId,
        String subscriptionScheduleExpression,
        String approvalTicket,
        String useStartDate,
        String useEndDate,
        String dataScope,
        String executionMessage,
        String trustedCredentialId,
        String stsGrantId,
        String trustStatus,
        String updatedAt,
        List<ApplicationItemVO> items,
        List<ApplicationAttachmentVO> attachments,
        List<ApplicationExecutionRecordVO> executions) {
}
