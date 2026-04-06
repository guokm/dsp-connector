package org.tds.warehouse;

import java.util.LinkedHashMap;
import java.util.Map;

public record WarehouseQueryTemplate(
        String id,
        WarehouseQueryMode mode,
        String endpoint,
        String sql,
        String tableName,
        String httpMethod,
        String bodyTemplate,
        Map<String, String> headers,
        String fileName,
        String mediaType,
        int timeoutSeconds,
        int fetchSize,
        String nodeDid,
        String transferType) {

    public WarehouseQueryTemplate {
        headers = Map.copyOf(new LinkedHashMap<>(headers));
    }
}
