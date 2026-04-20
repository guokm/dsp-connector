package org.tds.enterprise.foundation.integration.retry.contract.vo;

/**
 * 集成补偿任务视图对象。
 */
public record IntegrationRetryTaskVO(
        String retryTaskId,
        String outboxEventId,
        String taskType,
        String businessType,
        String businessId,
        String taskStatus,
        Integer retryCount,
        Integer maxRetryCount,
        String nextRetryAt,
        String lastErrorMessage,
        String deadLetterReason,
        String deadLetterAt,
        String updatedAt) {
}
