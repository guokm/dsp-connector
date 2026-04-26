package org.tds.market.domain.connector.infrastructure.persistence.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;

@TableName("market_connector")
public class MarketConnectorEntity {
    @TableId
    public String connectorId;
    public String connectorName;
    public String ownerOrgId;
    public String ownerOrgName;
    public String participantId;
    public String connectorDid;
    public String protocolAddress;
    public String managementBaseUrl;
    public String deploymentMode;
    public String capabilitiesJson;
    public String healthStatus;
    public String trustStatus;
    public String status;
    public LocalDateTime lastHeartbeatAt;
    public LocalDateTime lastCatalogSyncedAt;
}
