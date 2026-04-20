package org.tds.enterprise.foundation.integration.service;

/**
 * 底座集成执行结果。
 */
public record IntegrationExecutionResult(
        boolean success,
        String status,
        String summary,
        String errorMessage) {
}
