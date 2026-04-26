package org.tds.market.domain.application;

import java.util.List;
import java.util.Map;
import org.tds.market.domain.model.MarketModels.MarketConnector;

public interface ConnectorCatalogClient {
    CatalogFetchResult fetch(MarketConnector connector);

    default boolean authoritative() {
        return false;
    }

    record CatalogFetchResult(
            String sourceUrl,
            String rawPayload,
            List<Map<String, Object>> assets,
            String syncStatus) {
    }
}
