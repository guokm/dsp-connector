package org.tds.enterprise.domain.subscription.contract.vo;

/**
 * 订阅任务视图对象。
 */
public record SubscriptionTaskVO(
        String subscriptionTaskId,
        String applicationOrderNo,
        String assetName,
        String endpointId,
        String scheduleExpression,
        String status,
        String creator,
        String settlementId,
        String rewardStatus,
        String lastExecutionAt) {
}
