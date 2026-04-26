package org.tds.market.domain.application;

import java.util.List;
import java.util.Map;
import org.tds.market.domain.model.MarketModels.MarketConnector;

public class LocalConnectorCatalogClient implements ConnectorCatalogClient {
    @Override
    public CatalogFetchResult fetch(MarketConnector connector) {
        return new CatalogFetchResult(
                connector.managementBaseUrl() + "/catalog",
                "{}",
                List.of(),
                "SYNCED");
    }
}
