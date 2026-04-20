package org.tds.warehouse;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public record WarehouseExecutionPlan(
        WarehouseQueryMode mode,
        String requestId,
        String assetId,
        String templateId,
        String endpoint,
        String sql,
        String tableName,
        List<String> queryParameters,
        String httpMethod,
        String bodyTemplate,
        Map<String, String> headers,
        String fileName,
        String mediaType,
        int timeoutSeconds,
        int fetchSize,
        String rawQuery,
        String nodeDid,
        String transferType,
        String rewardNodeAddress,
        String rewardNodeDid,
        String connectorId,
        String connectorName,
        String publisherUserId,
        String publisherOrgId,
        String ownerDeptId,
        String jdbcUser,
        String jdbcPassword) {

    public WarehouseExecutionPlan {
        queryParameters = List.copyOf(queryParameters);
        headers = Map.copyOf(new LinkedHashMap<>(headers));
    }
}
