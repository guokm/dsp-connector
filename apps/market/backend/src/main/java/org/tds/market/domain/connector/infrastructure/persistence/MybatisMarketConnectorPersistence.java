package org.tds.market.domain.connector.infrastructure.persistence;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Repository;
import org.tds.market.domain.connector.infrastructure.persistence.entity.MarketConnectorEntity;
import org.tds.market.domain.connector.infrastructure.persistence.mapper.MarketConnectorMapper;
import org.tds.market.domain.model.MarketModels.MarketConnector;

@Repository
@Profile("mysql")
public class MybatisMarketConnectorPersistence implements MarketConnectorPersistence {
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();
    private final MarketConnectorMapper connectorMapper;

    public MybatisMarketConnectorPersistence(MarketConnectorMapper connectorMapper) {
        this.connectorMapper = connectorMapper;
    }

    @Override
    public void saveConnector(MarketConnector connector) {
        var entity = toEntity(connector);
        if (connectorMapper.updateById(entity) == 0) {
            connectorMapper.insert(entity);
        }
    }

    private MarketConnectorEntity toEntity(MarketConnector connector) {
        var entity = new MarketConnectorEntity();
        entity.connectorId = connector.connectorId();
        entity.connectorName = connector.connectorName();
        entity.ownerOrgId = connector.ownerOrgId();
        entity.ownerOrgName = connector.ownerOrgName();
        entity.participantId = connector.participantId();
        entity.connectorDid = connector.connectorDid();
        entity.protocolAddress = connector.protocolAddress();
        entity.managementBaseUrl = connector.managementBaseUrl();
        entity.deploymentMode = connector.deploymentMode();
        entity.capabilitiesJson = jsonArray(connector.capabilities());
        entity.healthStatus = connector.healthStatus();
        entity.trustStatus = connector.trustStatus();
        entity.status = connector.status();
        entity.lastHeartbeatAt = connector.lastHeartbeatAt();
        entity.lastCatalogSyncedAt = connector.lastCatalogSyncedAt();
        return entity;
    }

    private String jsonArray(java.util.List<String> values) {
        try {
            return OBJECT_MAPPER.writeValueAsString(values == null ? java.util.List.of() : values);
        } catch (Exception ex) {
            return "[]";
        }
    }
}
