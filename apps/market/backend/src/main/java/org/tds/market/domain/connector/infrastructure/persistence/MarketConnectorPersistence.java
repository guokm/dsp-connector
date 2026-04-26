package org.tds.market.domain.connector.infrastructure.persistence;

import org.tds.market.domain.model.MarketModels.MarketConnector;

public interface MarketConnectorPersistence {
    void saveConnector(MarketConnector connector);
}
