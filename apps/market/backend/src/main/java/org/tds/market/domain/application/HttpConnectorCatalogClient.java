package org.tds.market.domain.application;

import java.util.List;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.tds.market.app.config.MarketIntegrationProperties;
import org.tds.market.domain.model.MarketModels.MarketConnector;

@Component
@ConditionalOnProperty(name = "tds.market.connector-catalog.mode", havingValue = "real")
public class HttpConnectorCatalogClient implements ConnectorCatalogClient {
    private final RestClient restClient = RestClient.create();
    private final MarketIntegrationProperties properties;

    public HttpConnectorCatalogClient(MarketIntegrationProperties properties) {
        this.properties = properties;
    }

    @Override
    public CatalogFetchResult fetch(MarketConnector connector) {
        var catalog = properties.getConnectorCatalog();
        var url = MarketHttpSupport.absoluteUrl(connector.managementBaseUrl(), catalog.getCatalogPath());
        var response = MarketHttpSupport.getForMap(restClient, url, catalog.getAuthHeader(), catalog.getAuthToken());
        return new CatalogFetchResult(
                url,
                MarketHttpSupport.json(response),
                MarketHttpSupport.items(response),
                firstText(MarketHttpSupport.text(response, "status"), "SYNCED"));
    }

    @Override
    public boolean authoritative() {
        return true;
    }

    private String firstText(String first, String second) {
        return org.springframework.util.StringUtils.hasText(first) ? first : second;
    }
}
