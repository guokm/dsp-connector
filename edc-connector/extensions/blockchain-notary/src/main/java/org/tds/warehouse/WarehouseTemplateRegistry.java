package org.tds.warehouse;

import org.eclipse.edc.spi.monitor.Monitor;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Properties;
import java.util.TreeSet;

public class WarehouseTemplateRegistry {
    private static final String PREFIX = "warehouse.query.";

    private final Map<String, WarehouseQueryTemplate> templates;

    private WarehouseTemplateRegistry(Map<String, WarehouseQueryTemplate> templates) {
        this.templates = Map.copyOf(templates);
    }

    public static WarehouseTemplateRegistry load(String filePath, Monitor monitor) {
        if (filePath == null || filePath.isBlank()) {
            monitor.warning("Warehouse template file path is blank. No templates will be loaded.");
            return empty();
        }

        var path = Path.of(filePath);
        if (!Files.exists(path)) {
            monitor.warning("Warehouse template file not found: " + filePath + ". Inline mode or mockData will be required.");
            return empty();
        }

        var properties = new Properties();
        try (InputStream inputStream = Files.newInputStream(path)) {
            properties.load(inputStream);
        } catch (IOException e) {
            monitor.warning("Failed to load warehouse template file " + filePath + ": " + e.getMessage());
            return empty();
        }

        Map<String, Map<String, String>> grouped = new LinkedHashMap<>();
        for (String propertyName : new TreeSet<>(properties.stringPropertyNames())) {
            if (!propertyName.startsWith(PREFIX)) {
                continue;
            }

            var remainder = propertyName.substring(PREFIX.length());
            var separatorIndex = remainder.indexOf('.');
            if (separatorIndex < 0) {
                continue;
            }

            var queryId = remainder.substring(0, separatorIndex);
            var key = remainder.substring(separatorIndex + 1);
            grouped.computeIfAbsent(queryId, ignored -> new LinkedHashMap<>())
                    .put(key, properties.getProperty(propertyName));
        }

        Map<String, WarehouseQueryTemplate> templates = new LinkedHashMap<>();
        for (var entry : grouped.entrySet()) {
            try {
                var template = buildTemplate(entry.getKey(), entry.getValue());
                templates.put(template.id(), template);
            } catch (IllegalArgumentException e) {
                monitor.warning("Skipping warehouse query template '" + entry.getKey() + "': " + e.getMessage());
            }
        }

        monitor.info("Loaded " + templates.size() + " warehouse query template(s) from " + filePath + ".");
        return new WarehouseTemplateRegistry(templates);
    }

    public static WarehouseTemplateRegistry empty() {
        return new WarehouseTemplateRegistry(Map.of());
    }

    public Optional<WarehouseQueryTemplate> findTemplate(String templateId) {
        return Optional.ofNullable(templates.get(templateId));
    }

    public java.util.List<WarehouseQueryTemplate> templates() {
        return java.util.List.copyOf(templates.values());
    }

    private static WarehouseQueryTemplate buildTemplate(String id, Map<String, String> values) {
        var name = trimToNull(values.get("name"));
        var description = trimToNull(values.get("description"));
        var mode = WarehouseQueryMode.valueOf(values.getOrDefault("mode", "JDBC").trim().toUpperCase());
        var endpoint = require(values, "endpoint");
        var sql = trimToNull(values.get("sql"));
        var tableName = trimToNull(values.get("tableName"));
        var httpMethod = values.getOrDefault("httpMethod", "GET").trim().toUpperCase();
        var bodyTemplate = trimToNull(values.get("bodyTemplate"));
        var fileName = trimToNull(values.get("fileName"));
        var mediaType = trimToNull(values.get("mediaType"));
        var timeoutSeconds = parseInt(values.get("timeoutSeconds"), 30);
        var fetchSize = parseInt(values.get("fetchSize"), 500);
        var nodeDid = trimToNull(values.get("nodeDid"));
        var transferType = values.getOrDefault("transferType", "OUT").trim().toUpperCase();
        var parameterExample = trimToNull(values.get("parameterExample"));
        var parameterDescription = trimToNull(values.get("parameterDescription"));
        var enabled = parseBoolean(values.get("enabled"), true);

        if (mode == WarehouseQueryMode.JDBC && sql == null && tableName == null) {
            throw new IllegalArgumentException("JDBC template requires either sql or tableName.");
        }

        Map<String, String> headers = new HashMap<>();
        values.forEach((key, value) -> {
            if (key.startsWith("headers.")) {
                headers.put(key.substring("headers.".length()), value);
            }
        });

        return new WarehouseQueryTemplate(id, name, description, mode, endpoint, sql, tableName, httpMethod, bodyTemplate, headers,
                fileName, mediaType, timeoutSeconds, fetchSize, nodeDid, transferType, parameterExample, parameterDescription, enabled);
    }

    private static String require(Map<String, String> values, String key) {
        var value = trimToNull(values.get(key));
        if (value == null) {
            throw new IllegalArgumentException("Missing required key '" + key + "'.");
        }
        return value;
    }

    private static int parseInt(String value, int defaultValue) {
        if (value == null || value.isBlank()) {
            return defaultValue;
        }

        return Integer.parseInt(value.trim());
    }

    private static boolean parseBoolean(String value, boolean defaultValue) {
        if (value == null || value.isBlank()) {
            return defaultValue;
        }
        return Boolean.parseBoolean(value.trim());
    }

    private static String trimToNull(String value) {
        if (value == null) {
            return null;
        }

        var trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
