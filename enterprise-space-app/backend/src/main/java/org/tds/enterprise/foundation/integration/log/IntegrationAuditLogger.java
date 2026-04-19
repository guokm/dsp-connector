package org.tds.enterprise.foundation.integration.log;

public interface IntegrationAuditLogger {

    void log(IntegrationAuditRecord record);
}
