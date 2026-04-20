package org.tds.enterprise.foundation.integration.service;

import org.springframework.stereotype.Service;
import org.tds.enterprise.foundation.integration.client.TdsCatalogClient;
import org.tds.enterprise.foundation.integration.context.TdsRequestContext;
import org.tds.enterprise.foundation.integration.log.IntegrationAuditLogger;
import org.tds.enterprise.foundation.integration.log.IntegrationAuditRecord;
import org.tds.sdk.TdsTypedSpaceClient;

@Service
public class TdsCatalogIntegrationService {
    private final TdsCatalogClient catalogClient;
    private final IntegrationAuditLogger auditLogger;

    public TdsCatalogIntegrationService(TdsCatalogClient catalogClient, IntegrationAuditLogger auditLogger) {
        this.catalogClient = catalogClient;
        this.auditLogger = auditLogger;
    }

    public TdsTypedSpaceClient.CatalogResponse requestCatalog(
            TdsRequestContext context,
            String businessId,
            TdsTypedSpaceClient.CatalogRequest request) {
        var start = System.currentTimeMillis();
        try {
            var response = catalogClient.requestCatalog(request);
            auditLogger.log(new IntegrationAuditRecord(
                    context.requestId(),
                    context.tenantId(),
                    context.orgId(),
                    context.userId(),
                    "CATALOG_SYNC",
                    businessId,
                    "TDS",
                    "requestCatalog",
                    summarizeRequest(request),
                    summarizeCatalog(response),
                    true,
                    null,
                    System.currentTimeMillis() - start));
            return response;
        } catch (RuntimeException ex) {
            auditLogger.log(new IntegrationAuditRecord(
                    context.requestId(),
                    context.tenantId(),
                    context.orgId(),
                    context.userId(),
                    "CATALOG_SYNC",
                    businessId,
                    "TDS",
                    "requestCatalog",
                    summarizeRequest(request),
                    null,
                    false,
                    ex.getMessage(),
                    System.currentTimeMillis() - start));
            throw ex;
        }
    }

    private String summarizeRequest(TdsTypedSpaceClient.CatalogRequest request) {
        if (request == null) {
            return "catalogRequest=null";
        }
        return "providerDid=%s,counterPartyDid=%s,connectorDid=%s,protocol=%s"
                .formatted(request.providerDid(), request.counterPartyDid(), request.connectorDid(), request.protocol());
    }

    private String summarizeCatalog(TdsTypedSpaceClient.CatalogResponse response) {
        return response == null || response.datasets() == null
                ? "datasetCount=0"
                : "datasetCount=%d".formatted(response.datasets().size());
    }
}
