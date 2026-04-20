package org.tds.enterprise.domain.subscription.contract.vo;

/**
 * 回调日志视图对象。
 */
public record SubscriptionCallbackLogVO(
        String callbackLogId,
        String subscriptionTaskId,
        String endpointId,
        String callbackUrl,
        String callbackStatus,
        Integer retryCount,
        String responseSummary,
        String nextRetryAt,
        String createdAt) {
}
