package org.tds.enterprise.domain.contract;

public record AuditEventSummary(
        String eventCode,
        String tenantCode,
        String actor,
        String action,
        String targetType,
        String targetCode,
        String result,
        String eventTime
) {
}
