package org.tds.enterprise.foundation.integration.log;

public record IntegrationAuditRecord(
        String requestId,
        String tenantId,
        String orgId,
        String userId,
        String businessType,
        String businessId,
        String integrationTarget,
        String operationName,
        String requestSummary,
        String responseSummary,
        boolean success,
        String errorMessage,
        long durationMs) {
}
