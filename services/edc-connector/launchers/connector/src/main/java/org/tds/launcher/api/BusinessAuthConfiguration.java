package org.tds.launcher.api;

import java.util.Arrays;
import java.util.List;

/**
 * Aggregates the business-auth settings for the custom TDS management endpoints.
 * The goal is to keep enterprise IAM/gateway integration concerns explicit and centralized.
 */
record BusinessAuthConfiguration(
        boolean enabled,
        String mode,
        String issuer,
        String jwksUrl,
        String userHeader,
        String orgHeader,
        String rolesHeader,
        String connectorHeader,
        String apiKeyHeader,
        String apiKey,
        List<String> skipPaths) {

    static BusinessAuthConfiguration of(boolean enabled,
            String mode,
            String issuer,
            String jwksUrl,
            String userHeader,
            String orgHeader,
            String rolesHeader,
            String connectorHeader,
            String apiKeyHeader,
            String apiKey,
            String skipPaths) {
        return new BusinessAuthConfiguration(
                enabled,
                normalize(mode, "none"),
                normalize(issuer, ""),
                normalize(jwksUrl, ""),
                normalize(userHeader, "X-TDS-Auth-User"),
                normalize(orgHeader, "X-TDS-Auth-Org"),
                normalize(rolesHeader, "X-TDS-Auth-Roles"),
                normalize(connectorHeader, "X-TDS-Auth-Connector"),
                normalize(apiKeyHeader, "X-TDS-Business-Key"),
                normalize(apiKey, ""),
                parsePaths(skipPaths)
        );
    }

    boolean isActive() {
        return enabled && !"none".equals(normalizedMode());
    }

    boolean isSupportedMode() {
        return "header".equals(normalizedMode()) || "api-key".equals(normalizedMode());
    }

    String normalizedMode() {
        return normalize(mode, "none").toLowerCase();
    }

    boolean shouldSkip(String requestPath) {
        var normalizedPath = normalizePath(requestPath);
        return skipPaths.stream().anyMatch(candidate -> candidate.equals(normalizedPath));
    }

    private static List<String> parsePaths(String value) {
        if (value == null || value.isBlank()) {
            return List.of("/tds/status");
        }
        return Arrays.stream(value.split(","))
                .map(String::trim)
                .filter(path -> !path.isBlank())
                .map(BusinessAuthConfiguration::normalizePath)
                .distinct()
                .toList();
    }

    private static String normalize(String value, String defaultValue) {
        if (value == null || value.isBlank()) {
            return defaultValue;
        }
        return value.trim();
    }

    private static String normalizePath(String value) {
        if (value == null || value.isBlank()) {
            return "/";
        }
        var path = value.startsWith("/") ? value : "/" + value;
        return path.replaceAll("/+", "/");
    }
}
