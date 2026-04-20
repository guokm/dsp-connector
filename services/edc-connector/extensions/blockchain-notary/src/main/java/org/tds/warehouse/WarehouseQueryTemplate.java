package org.tds.warehouse;

import java.util.LinkedHashMap;
import java.util.Map;

public record WarehouseQueryTemplate(
        String id,
        String name,
        String description,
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
        String transferType,
        String parameterExample,
        String parameterDescription,
        boolean enabled) {

    public WarehouseQueryTemplate {
        headers = Map.copyOf(new LinkedHashMap<>(headers));
    }
}
