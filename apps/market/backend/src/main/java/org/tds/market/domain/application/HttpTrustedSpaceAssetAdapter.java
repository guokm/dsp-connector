package org.tds.market.domain.application;

import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.tds.market.app.config.MarketIntegrationProperties;

@Component
@ConditionalOnProperty(name = "tds.market.trusted-space.mode", havingValue = "real")
public class HttpTrustedSpaceAssetAdapter implements TrustedSpaceAssetAdapter {
    private final RestClient restClient = RestClient.create();
    private final MarketIntegrationProperties properties;

    public HttpTrustedSpaceAssetAdapter(MarketIntegrationProperties properties) {
        this.properties = properties;
    }

    @Override
    public AssetCreationResult createAsset(CreateAssetCommand command) {
        var trustedSpace = properties.getTrustedSpace();
        var payload = new LinkedHashMap<String, Object>();
        payload.put("commandKey", command.commandKey());
        payload.put("listingId", command.listingId());
        payload.put("title", command.title());
        payload.put("providerOrgId", command.providerOrgId());
        payload.put("providerConnectorId", command.providerConnectorId());
        payload.put("detailUrl", command.detailUrl());
        payload.put("metadata", command.metadata() == null ? Map.of() : command.metadata());
        var response = MarketHttpSupport.postForMap(restClient,
                MarketHttpSupport.absoluteUrl(trustedSpace.getBaseUrl(), trustedSpace.getAssetCreatePath()),
                payload,
                trustedSpace.getAuthHeader(),
                trustedSpace.getAuthToken());
        var metadata = new LinkedHashMap<String, Object>(response);
        metadata.putIfAbsent("detailUrl", command.detailUrl());
        metadata.putIfAbsent("providerConnectorId", command.providerConnectorId());
        return new AssetCreationResult(
                firstText(MarketHttpSupport.text(response, "assetId", "@id", "id"), command.listingId()),
                firstText(MarketHttpSupport.text(response, "status"), "CREATED"),
                firstText(MarketHttpSupport.text(response, "message"), "trusted-space asset created"),
                metadata);
    }

    private String firstText(String first, String second) {
        return org.springframework.util.StringUtils.hasText(first) ? first : second;
    }
}
