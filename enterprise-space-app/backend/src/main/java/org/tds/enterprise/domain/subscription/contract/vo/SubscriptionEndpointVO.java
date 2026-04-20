package org.tds.enterprise.domain.subscription.contract.vo;

/**
 * 订阅回调端点视图对象。
 */
public record SubscriptionEndpointVO(
        String endpointId,
        String endpointName,
        String callbackUrl,
        String status,
        String creator,
        String updatedAt) {
}
