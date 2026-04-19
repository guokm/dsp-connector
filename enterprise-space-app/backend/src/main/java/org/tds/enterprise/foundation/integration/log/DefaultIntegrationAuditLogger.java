package org.tds.enterprise.foundation.integration.log;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.tds.enterprise.foundation.integration.log.persistence.repository.IntegrationAuditLogRepository;

@Component
public class DefaultIntegrationAuditLogger implements IntegrationAuditLogger {
    private static final Logger log = LoggerFactory.getLogger(DefaultIntegrationAuditLogger.class);
    private final IntegrationAuditLogRepository integrationAuditLogRepository;

    public DefaultIntegrationAuditLogger(IntegrationAuditLogRepository integrationAuditLogRepository) {
        this.integrationAuditLogRepository = integrationAuditLogRepository;
    }

    @Override
    public void log(IntegrationAuditRecord record) {
        log.info(
                "tds.integration requestId={} tenantId={} orgId={} userId={} businessType={} businessId={} target={} op={} success={} durationMs={} request={} response={} error={}",
                record.requestId(),
                record.tenantId(),
                record.orgId(),
                record.userId(),
                record.businessType(),
                record.businessId(),
                record.integrationTarget(),
                record.operationName(),
                record.success(),
                record.durationMs(),
                record.requestSummary(),
                record.responseSummary(),
                record.errorMessage());
        integrationAuditLogRepository.save(record);
    }
}
