package org.tds.enterprise.domain.subscription.contract.vo;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 回调日志视图对象。
 */
@Schema(description = "订阅回调日志视图对象")
public record SubscriptionCallbackLogVO(
        @Schema(description = "回调日志编号", example = "callback-61a049ee")
        String callbackLogId,
        @Schema(description = "订阅任务编号", example = "sub-001")
        String subscriptionTaskId,
        @Schema(description = "回调端点编号", example = "endpoint-001")
        String endpointId,
        @Schema(description = "回调地址", example = "https://callback.example.com/analysis")
        String callbackUrl,
        @Schema(description = "回调状态", example = "SUCCESS")
        String callbackStatus,
        @Schema(description = "重试次数", example = "0")
        Integer retryCount,
        @Schema(description = "响应摘要", example = "SIMULATED HTTP 200; eventId=event-04b4e1c9")
        String responseSummary,
        @Schema(description = "回调事件编号，用于全链路追踪", example = "event-04b4e1c9")
        String eventId,
        @Schema(description = "回调幂等键，下游系统按该值去重", example = "sub-callback-5bc81343e14374579132a7f0")
        String idempotencyKey,
        @Schema(description = "签名算法，配置密钥时为 HMAC-SHA256", example = "HMAC-SHA256")
        String signatureAlgorithm,
        @Schema(description = "签名摘要", example = "776956ecc98d0b5fe5909c068a0eed54e5fbd10f4479eba9444ce837546e7048")
        String signatureValue,
        @Schema(description = "请求头摘要，便于运维排障", example = "eventId=event-04b4e1c9; timestamp=1776692465323")
        String requestHeadersSummary,
        @Schema(description = "下次重试时间", example = "-")
        String nextRetryAt,
        @Schema(description = "创建时间", example = "2026-04-20 21:41")
        String createdAt) {
}
