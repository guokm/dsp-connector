package org.tds.market.domain.application;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.tds.market.app.config.MarketIntegrationProperties;
import org.tds.market.domain.model.MarketModels.IssueStsRequest;

@Component
@ConditionalOnProperty(name = "tds.market.trusted-space.mode", havingValue = "real")
public class HttpTrustedSpaceExchangeAdapter implements TrustedSpaceExchangeAdapter {
    private final RestClient restClient = RestClient.create();
    private final MarketIntegrationProperties properties;

    public HttpTrustedSpaceExchangeAdapter(MarketIntegrationProperties properties) {
        this.properties = properties;
    }

    @Override
    public StsTokenIssue issueStsToken(IssueStsRequest request) {
        var trustedSpace = properties.getTrustedSpace();
        var payload = new LinkedHashMap<String, Object>();
        payload.put("participantId", request.connectorId());
        payload.put("partnerOrgId", request.subjectOrgId());
        payload.put("subjectOrgId", request.subjectOrgId());
        payload.put("requesterUserId", request.subjectAccountId());
        payload.put("requesterOrgId", request.subjectOrgId());
        payload.put("audience", request.audience());
        payload.put("scope", request.scope());
        payload.put("ttlMinutes", trustedSpace.getStsTtlMinutes());
        payload.put("businessRefType", "MARKET_ORDER");
        payload.put("businessRefId", request.orderId());
        payload.put("metadata", MapBuilder.of(
                "assetId", request.assetId(),
                "listingId", request.listingId(),
                "connectorId", request.connectorId()));
        var baseUrl = firstText(trustedSpace.getIdentityServiceBaseUrl(), trustedSpace.getBaseUrl());
        var response = MarketHttpSupport.postForMap(restClient,
                MarketHttpSupport.absoluteUrl(baseUrl, trustedSpace.getIdentityStsIssuePath()),
                payload,
                trustedSpace.getAuthHeader(),
                trustedSpace.getAuthToken());
        var issuedAt = firstDateTime(response, "issuedAt", "createTime");
        return new StsTokenIssue(
                firstText(MarketHttpSupport.text(response, "grantId"), "sts-" + request.orderId()),
                MarketHttpSupport.text(response, "tokenFingerprint", "accessToken"),
                firstText(MarketHttpSupport.text(response, "status"), "ACTIVE"),
                issuedAt == null ? LocalDateTime.now() : issuedAt,
                firstDateTime(response, "expiresAt"),
                "identity-service STS issue response");
    }

    @Override
    public DataExchangeStart startDataExchange(DataExchangeCommand command) {
        var trustedSpace = properties.getTrustedSpace();
        var payload = new LinkedHashMap<String, Object>();
        payload.put("orderId", command.orderId());
        payload.put("listingId", command.listingId());
        payload.put("assetId", command.assetId());
        payload.put("providerConnectorId", command.providerConnectorId());
        payload.put("consumerConnectorId", command.consumerConnectorId());
        payload.put("stsGrantId", command.stsGrantId());
        payload.put("commandKey", command.commandKey());
        var response = MarketHttpSupport.postForMap(restClient,
                MarketHttpSupport.absoluteUrl(trustedSpace.getBaseUrl(), trustedSpace.getExchangeStartPath()),
                payload,
                trustedSpace.getAuthHeader(),
                trustedSpace.getAuthToken());
        var startedAt = firstDateTime(response, "startedAt", "createTime");
        return new DataExchangeStart(
                firstText(MarketHttpSupport.text(response, "executionId", "id"), "exec-" + command.orderId()),
                MarketHttpSupport.text(response, "negotiationId"),
                MarketHttpSupport.text(response, "contractAgreementId", "contractId"),
                MarketHttpSupport.text(response, "transferId"),
                firstText(MarketHttpSupport.text(response, "exchangeStatus", "transferStatus", "status"), "STARTED"),
                MarketHttpSupport.text(response, "errorMessage", "message"),
                startedAt == null ? LocalDateTime.now() : startedAt,
                firstDateTime(response, "completedAt", "updateTime"),
                "trusted-space exchange response");
    }

    private LocalDateTime firstDateTime(java.util.Map<String, Object> response, String... keys) {
        for (String key : keys) {
            var value = MarketHttpSupport.dateTime(response, key);
            if (value != null) {
                return value;
            }
        }
        return null;
    }

    private String firstText(String first, String second) {
        return org.springframework.util.StringUtils.hasText(first) ? first : second;
    }
}
