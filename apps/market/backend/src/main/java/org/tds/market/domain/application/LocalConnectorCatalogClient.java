package org.tds.market.domain.application;

import java.util.List;
import java.util.Map;
import org.tds.market.domain.model.MarketModels.MarketConnector;

public class LocalConnectorCatalogClient implements ConnectorCatalogClient {
    @Override
    public CatalogFetchResult fetch(MarketConnector connector) {
        List<Map<String, Object>> assets = switch (connector.connectorId()) {
            case "connector-a" -> List.<Map<String, Object>>of(
                    Map.of(
                            "assetId", "asset-credit-risk",
                            "listingId", "listing-credit-risk",
                            "globalAssetKey", "did:tds:connector-a:asset-credit-risk:v1",
                            "title", "企业信用风险评分",
                            "summary", "企业 A Provider Connector 已上架的信用风险评分资产。",
                            "category", "企业征信",
                            "applyMode", "APPROVAL_REQUIRED",
                            "visibility", "ENTERPRISE_ONLY",
                            "listingStatus", "ACTIVE",
                            "detailUrl", "https://enterprise-a.example.com/assets/asset-credit-risk"),
                    Map.of(
                            "assetId", "asset-business-change",
                            "listingId", "listing-business-change",
                            "globalAssetKey", "did:tds:connector-a:asset-business-change:v1",
                            "title", "工商变更事件流",
                            "summary", "企业 A Provider Connector 已上架的工商变更订阅资产。",
                            "category", "企业工商",
                            "applyMode", "APPROVAL_REQUIRED",
                            "visibility", "PUBLIC",
                            "listingStatus", "ACTIVE",
                            "detailUrl", "https://enterprise-a.example.com/assets/asset-business-change"));
            case "connector-b" -> List.<Map<String, Object>>of(Map.of(
                    "assetId", "asset-supply-order",
                    "listingId", "listing-supply-order",
                    "globalAssetKey", "did:tds:connector-b:asset-supply-order:v1",
                    "title", "供应链订单指数",
                    "summary", "企业 B Connector 已上架的供应链订单指数。",
                    "category", "供应链",
                    "applyMode", "OPEN",
                    "visibility", "PUBLIC",
                    "listingStatus", "ACTIVE",
                    "detailUrl", "https://enterprise-b.example.com/assets/asset-supply-order"));
            case "connector-c" -> List.<Map<String, Object>>of(Map.of(
                    "assetId", "asset-device-health",
                    "listingId", "listing-device-health",
                    "globalAssetKey", "did:tds:connector-c:asset-device-health:v1",
                    "title", "设备健康状态摘要",
                    "summary", "企业 C Connector 已上架的设备健康摘要资产。",
                    "category", "工业设备",
                    "applyMode", "OPEN",
                    "visibility", "PUBLIC",
                    "listingStatus", "ACTIVE",
                    "detailUrl", "https://enterprise-c.example.com/assets/asset-device-health"));
            default -> List.<Map<String, Object>>of();
        };
        return new CatalogFetchResult(
                connector.managementBaseUrl() + "/catalog",
                "{\"source\":\"local-connector-catalog\"}",
                assets,
                "SYNCED");
    }
}
