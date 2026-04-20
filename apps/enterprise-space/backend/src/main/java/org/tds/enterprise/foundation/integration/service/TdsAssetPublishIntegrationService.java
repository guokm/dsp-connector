package org.tds.enterprise.foundation.integration.service;

import org.springframework.stereotype.Service;
import org.tds.enterprise.foundation.integration.client.TdsAssetClient;
import org.tds.enterprise.foundation.integration.context.TdsRequestContext;
import org.tds.enterprise.foundation.integration.log.IntegrationAuditLogger;
import org.tds.enterprise.foundation.integration.log.IntegrationAuditRecord;
import org.tds.sdk.TdsTypedSpaceClient;

@Service
public class TdsAssetPublishIntegrationService {
    private final TdsAssetClient assetClient;
    private final IntegrationAuditLogger auditLogger;

    public TdsAssetPublishIntegrationService(TdsAssetClient assetClient, IntegrationAuditLogger auditLogger) {
        this.assetClient = assetClient;
        this.auditLogger = auditLogger;
    }

    public TdsTypedSpaceClient.PublishDataOfferingResponse publishDataOffering(
            TdsRequestContext context,
            String publishOrderNo,
            TdsTypedSpaceClient.PublishDataOfferingRequest request) {
        var start = System.currentTimeMillis();
        try {
            var response = assetClient.publishDataOffering(request);
            auditLogger.log(new IntegrationAuditRecord(
                    context.requestId(),
                    context.tenantId(),
                    context.orgId(),
                    context.userId(),
                    "ASSET_PUBLISH",
                    publishOrderNo,
                    "TDS",
                    "publishDataOffering",
                    summarizeRequest(request),
                    summarizeResponse(response),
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
                    "ASSET_PUBLISH",
                    publishOrderNo,
                    "TDS",
                    "publishDataOffering",
                    summarizeRequest(request),
                    null,
                    false,
                    ex.getMessage(),
                    System.currentTimeMillis() - start));
            throw ex;
        }
    }

    private String summarizeRequest(TdsTypedSpaceClient.PublishDataOfferingRequest request) {
        if (request == null || request.asset() == null) {
            return "publishRequest=null";
        }
        return "assetId=%s,name=%s".formatted(
                request.asset().id(),
                request.asset().properties() == null ? null : request.asset().properties().name());
    }

    private String summarizeResponse(TdsTypedSpaceClient.PublishDataOfferingResponse response) {
        return response == null
                ? "publishResponse=null"
                : "assetId=%s,policyId=%s,contractDefinitionCount=%d".formatted(
                        response.assetId(),
                        response.policyId(),
                        response.contractDefinitionIds() == null ? 0 : response.contractDefinitionIds().size());
    }
}
