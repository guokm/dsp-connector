package org.tds.market.domain.application;

import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;
import org.tds.market.app.config.MarketIntegrationProperties;

@Component
@ConditionalOnProperty(name = "tds.market.enterprise-detail.mode", havingValue = "real")
public class HttpEnterpriseAssetDetailClient implements EnterpriseAssetDetailClient {
    private final RestClient restClient = RestClient.create();
    private final MarketIntegrationProperties properties;

    public HttpEnterpriseAssetDetailClient(MarketIntegrationProperties properties) {
        this.properties = properties;
    }

    @Override
    public DetailFetchResult fetch(DetailFetchCommand command) {
        var url = StringUtils.hasText(command.detailApi()) ? command.detailApi() : command.detailUrl();
        EnterpriseDetailFetchPolicy.requireAllowedDetailUrl(url);
        var enterpriseDetail = properties.getEnterpriseDetail();
        Map<String, Object> response = null;
        RuntimeException lastError = null;
        for (int attempt = 1; attempt <= 2; attempt++) {
            try {
                response = MarketHttpSupport.getForMap(restClient, url, enterpriseDetail.getAuthHeader(), enterpriseDetail.getAuthToken());
                break;
            } catch (RuntimeException ex) {
                lastError = ex;
            }
        }
        if (response == null) {
            throw lastError == null ? new IllegalStateException("enterprise detail fetch failed") : lastError;
        }
        var signature = String.valueOf(response.getOrDefault("signatureVerified", "true"));
        if (!"true".equalsIgnoreCase(signature) && !"VERIFIED".equalsIgnoreCase(signature)) {
            throw new IllegalStateException("enterprise detail signature verification failed");
        }
        var payload = new LinkedHashMap<String, Object>();
        if (command.fallbackPayload() != null) {
            payload.putAll(command.fallbackPayload());
        }
        payload.putAll(response);
        payload.putIfAbsent("detailUrl", command.detailUrl());
        payload.putIfAbsent("detailApi", command.detailApi());
        return new DetailFetchResult(
                StringUtils.hasText(MarketHttpSupport.text(response, "status"))
                        ? MarketHttpSupport.text(response, "status")
                        : "SYNCED",
                payload,
                null);
    }
}
