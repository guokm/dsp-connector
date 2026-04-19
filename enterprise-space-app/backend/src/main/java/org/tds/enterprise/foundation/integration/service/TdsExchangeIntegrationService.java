package org.tds.enterprise.foundation.integration.service;

import org.springframework.stereotype.Service;
import org.tds.enterprise.foundation.integration.client.TdsExchangeClient;
import org.tds.enterprise.foundation.integration.context.TdsRequestContext;
import org.tds.enterprise.foundation.integration.log.IntegrationAuditLogger;
import org.tds.enterprise.foundation.integration.log.IntegrationAuditRecord;
import org.tds.sdk.TdsTypedSpaceClient;

@Service
public class TdsExchangeIntegrationService {
    private final TdsExchangeClient exchangeClient;
    private final IntegrationAuditLogger auditLogger;

    public TdsExchangeIntegrationService(TdsExchangeClient exchangeClient, IntegrationAuditLogger auditLogger) {
        this.exchangeClient = exchangeClient;
        this.auditLogger = auditLogger;
    }

    public TdsTypedSpaceClient.DataExchangeStartResponse startDataExchange(
            TdsRequestContext context,
            String applicationOrderNo,
            TdsTypedSpaceClient.DataExchangeStartRequest request) {
        var start = System.currentTimeMillis();
        try {
            var response = exchangeClient.startDataExchange(request);
            auditLogger.log(new IntegrationAuditRecord(
                    context.requestId(),
                    context.tenantId(),
                    context.orgId(),
                    context.userId(),
                    "APPLICATION_EXCHANGE",
                    applicationOrderNo,
                    "TDS",
                    "startDataExchange",
                    summarizeStartRequest(request),
                    summarizeStartResponse(response),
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
                    "APPLICATION_EXCHANGE",
                    applicationOrderNo,
                    "TDS",
                    "startDataExchange",
                    summarizeStartRequest(request),
                    null,
                    false,
                    ex.getMessage(),
                    System.currentTimeMillis() - start));
            throw ex;
        }
    }

    public TdsTypedSpaceClient.DataExchangeStatusResponse getExchangeStatus(
            TdsRequestContext context,
            String applicationOrderNo,
            TdsTypedSpaceClient.ExchangeStatusRequest request) {
        var start = System.currentTimeMillis();
        try {
            var response = exchangeClient.getExchangeStatus(request);
            auditLogger.log(new IntegrationAuditRecord(
                    context.requestId(),
                    context.tenantId(),
                    context.orgId(),
                    context.userId(),
                    "EXCHANGE_STATUS_SYNC",
                    applicationOrderNo,
                    "TDS",
                    "getExchangeStatus",
                    summarizeStatusRequest(request),
                    summarizeStatusResponse(response),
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
                    "EXCHANGE_STATUS_SYNC",
                    applicationOrderNo,
                    "TDS",
                    "getExchangeStatus",
                    summarizeStatusRequest(request),
                    null,
                    false,
                    ex.getMessage(),
                    System.currentTimeMillis() - start));
            throw ex;
        }
    }

    private String summarizeStartRequest(TdsTypedSpaceClient.DataExchangeStartRequest request) {
        if (request == null || request.transferRequest() == null) {
            return "exchangeRequest=null";
        }
        return "assetId=%s,contractId=%s,transferType=%s".formatted(
                request.transferRequest().assetId(),
                request.transferRequest().contractId(),
                request.transferRequest().transferType());
    }

    private String summarizeStartResponse(TdsTypedSpaceClient.DataExchangeStartResponse response) {
        return response == null
                ? "exchangeResponse=null"
                : "negotiationId=%s,contractAgreementId=%s,transferId=%s".formatted(
                        response.negotiationId(),
                        response.contractAgreementId(),
                        response.transferId());
    }

    private String summarizeStatusRequest(TdsTypedSpaceClient.ExchangeStatusRequest request) {
        if (request == null) {
            return "exchangeStatusRequest=null";
        }
        return "negotiationId=%s,transferId=%s,contractId=%s".formatted(
                request.negotiationId(),
                request.transferId(),
                request.contractId());
    }

    private String summarizeStatusResponse(TdsTypedSpaceClient.DataExchangeStatusResponse response) {
        return response == null || response.statusSummary() == null
                ? "statusSummary=null"
                : "negotiationState=%s,transferState=%s,completed=%s".formatted(
                        response.statusSummary().negotiationState(),
                        response.statusSummary().transferState(),
                        response.statusSummary().completed());
    }
}
