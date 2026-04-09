package org.tds.warehouse;

import org.eclipse.edc.spi.result.Result;
import org.eclipse.edc.spi.types.domain.DataAddress;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Supplier;
import java.util.regex.Pattern;

public class WarehouseAccessControlService {
    private static final Pattern SAFE_IDENTIFIER = Pattern.compile("[A-Za-z0-9_$.]+");
    private static final List<String> INLINE_SQL_BANNED_TOKENS = List.of(
            " update ", " insert ", " delete ", " drop ", " alter ", " truncate ", " merge ", " grant ", " revoke ", "--", "/*", "*/", ";");

    private final Supplier<WarehouseTemplateService> templateServiceSupplier;
    private final boolean allowInlineQueries;
    private final String defaultNodeDid;
    private final String defaultTransferType;
    private final String defaultRewardNodeAddress;
    private final String defaultRewardNodeDid;

    public WarehouseAccessControlService(Supplier<WarehouseTemplateService> templateServiceSupplier, boolean allowInlineQueries,
            String defaultNodeDid, String defaultTransferType, String defaultRewardNodeAddress, String defaultRewardNodeDid) {
        this.templateServiceSupplier = templateServiceSupplier;
        this.allowInlineQueries = allowInlineQueries;
        this.defaultNodeDid = defaultNodeDid;
        this.defaultTransferType = defaultTransferType;
        this.defaultRewardNodeAddress = defaultRewardNodeAddress;
        this.defaultRewardNodeDid = defaultRewardNodeDid;
    }

    public Result<WarehouseExecutionPlan> resolvePlan(String requestId, String assetId, DataAddress sourceDataAddress) {
        var templateId = firstNonBlank(
                trimToNull(sourceDataAddress.getStringProperty(WarehouseDataSourceFactory.QUERY_TEMPLATE_ID)),
                trimToNull(sourceDataAddress.getStringProperty(WarehouseDataSourceFactory.QUERY_TEMPLATE_LEGACY)));
        var queryParameters = parseQueryParameters(sourceDataAddress.getStringProperty(WarehouseDataSourceFactory.QUERY_PARAMS));

        if (templateId != null) {
            var templateService = templateServiceSupplier == null ? null : templateServiceSupplier.get();
            if (templateService == null) {
                return Result.failure("Warehouse template service is unavailable.");
            }

            return templateService.findActiveTemplate(templateId)
                    .map(template -> Result.success(buildTemplatePlan(requestId, assetId, sourceDataAddress, template, queryParameters)))
                    .orElseGet(() -> Result.failure("Unknown warehouse query template: " + templateId));
        }

        if (!allowInlineQueries) {
            return Result.failure("Inline warehouse queries are disabled. Provide queryTemplateId or enable tds.warehouse.allow.inline.");
        }

        return buildInlinePlan(requestId, assetId, sourceDataAddress, queryParameters);
    }

    private WarehouseExecutionPlan buildTemplatePlan(String requestId, String assetId, DataAddress sourceDataAddress,
            WarehouseQueryTemplate template, List<String> queryParameters) {
        var fileName = firstNonBlank(sourceDataAddress.getStringProperty(WarehouseDataSourceFactory.FILE_NAME), template.fileName(), assetId + ".csv");
        var mediaType = firstNonBlank(sourceDataAddress.getStringProperty(WarehouseDataSourceFactory.MEDIA_TYPE), template.mediaType(), "text/csv");
        var nodeDid = firstNonBlank(sourceDataAddress.getStringProperty(WarehouseDataSourceFactory.NODE_DID), template.nodeDid(), defaultNodeDid);
        var transferType = firstNonBlank(sourceDataAddress.getStringProperty(WarehouseDataSourceFactory.TRANSFER_TYPE), template.transferType(), defaultTransferType);
        var rewardNodeAddress = firstNonBlank(sourceDataAddress.getStringProperty(WarehouseDataSourceFactory.REWARD_NODE_ADDRESS), defaultRewardNodeAddress);
        var rewardNodeDid = firstNonBlank(sourceDataAddress.getStringProperty(WarehouseDataSourceFactory.REWARD_NODE_DID), defaultRewardNodeDid, nodeDid);
        var connectorId = firstNonBlank(sourceDataAddress.getStringProperty(WarehouseDataSourceFactory.CONNECTOR_ID));
        var connectorName = firstNonBlank(sourceDataAddress.getStringProperty(WarehouseDataSourceFactory.CONNECTOR_NAME), connectorId);
        var publisherUserId = firstNonBlank(sourceDataAddress.getStringProperty(WarehouseDataSourceFactory.PUBLISHER_USER_ID));
        var publisherOrgId = firstNonBlank(sourceDataAddress.getStringProperty(WarehouseDataSourceFactory.PUBLISHER_ORG_ID));
        var ownerDeptId = firstNonBlank(sourceDataAddress.getStringProperty(WarehouseDataSourceFactory.OWNER_DEPT_ID));
        var rawQuery = template.sql() != null ? template.sql() : "SELECT * FROM " + template.tableName();
        var bodyTemplate = firstNonBlank(sourceDataAddress.getStringProperty(WarehouseDataSourceFactory.QUERY_BODY), template.bodyTemplate());
        var httpMethod = firstNonBlank(sourceDataAddress.getStringProperty(WarehouseDataSourceFactory.QUERY_METHOD), template.httpMethod(), "GET");
        var headers = new LinkedHashMap<>(template.headers());
        headers.putAll(extractInlineHeaders(sourceDataAddress));

        return new WarehouseExecutionPlan(template.mode(), requestId, assetId, template.id(), template.endpoint(), template.sql(),
                template.tableName(), queryParameters, httpMethod.toUpperCase(Locale.ROOT), bodyTemplate, headers, fileName, mediaType,
                intProperty(sourceDataAddress, WarehouseDataSourceFactory.TIMEOUT_SECONDS, template.timeoutSeconds()),
                intProperty(sourceDataAddress, WarehouseDataSourceFactory.FETCH_SIZE, template.fetchSize()),
                rawQuery, nodeDid, transferType, rewardNodeAddress, rewardNodeDid,
                connectorId, connectorName,
                publisherUserId, publisherOrgId, ownerDeptId,
                sourceDataAddress.getStringProperty(WarehouseDataSourceFactory.JDBC_USER),
                sourceDataAddress.getStringProperty(WarehouseDataSourceFactory.JDBC_PASSWORD));
    }

    private Result<WarehouseExecutionPlan> buildInlinePlan(String requestId, String assetId, DataAddress sourceDataAddress, List<String> queryParameters) {
        var endpoint = trimToNull(sourceDataAddress.getStringProperty(WarehouseDataSourceFactory.QUERY_ENDPOINT));
        if (endpoint == null) {
            return Result.failure("Missing required property '" + WarehouseDataSourceFactory.QUERY_ENDPOINT + "' for inline warehouse query.");
        }

        var sql = trimToNull(sourceDataAddress.getStringProperty(WarehouseDataSourceFactory.QUERY_SQL));
        var tableName = trimToNull(sourceDataAddress.getStringProperty(WarehouseDataSourceFactory.TABLE_NAME));

        if (sql == null && tableName == null) {
            return Result.failure("Provide either '" + WarehouseDataSourceFactory.TABLE_NAME + "' or '" + WarehouseDataSourceFactory.QUERY_SQL + "' for inline warehouse query.");
        }

        if (tableName != null && !SAFE_IDENTIFIER.matcher(tableName).matches()) {
            return Result.failure("Unsafe tableName detected. Only letters, digits, underscore, dot and dollar are allowed.");
        }

        if (sql != null && !isSafeInlineSelect(sql)) {
            return Result.failure("Inline querySql must be a single SELECT statement without DDL / DML tokens.");
        }

        var mode = endpoint.startsWith("jdbc:") ? WarehouseQueryMode.JDBC : WarehouseQueryMode.HTTP;
        var rawQuery = sql != null ? sql : "SELECT * FROM " + tableName;
        var fileName = firstNonBlank(sourceDataAddress.getStringProperty(WarehouseDataSourceFactory.FILE_NAME), assetId + ".csv");
        var mediaType = firstNonBlank(sourceDataAddress.getStringProperty(WarehouseDataSourceFactory.MEDIA_TYPE), "text/csv");
        var transferType = firstNonBlank(sourceDataAddress.getStringProperty(WarehouseDataSourceFactory.TRANSFER_TYPE), defaultTransferType);
        var nodeDid = firstNonBlank(sourceDataAddress.getStringProperty(WarehouseDataSourceFactory.NODE_DID), defaultNodeDid);
        var rewardNodeAddress = firstNonBlank(sourceDataAddress.getStringProperty(WarehouseDataSourceFactory.REWARD_NODE_ADDRESS), defaultRewardNodeAddress);
        var rewardNodeDid = firstNonBlank(sourceDataAddress.getStringProperty(WarehouseDataSourceFactory.REWARD_NODE_DID), defaultRewardNodeDid, nodeDid);
        var connectorId = firstNonBlank(sourceDataAddress.getStringProperty(WarehouseDataSourceFactory.CONNECTOR_ID));
        var connectorName = firstNonBlank(sourceDataAddress.getStringProperty(WarehouseDataSourceFactory.CONNECTOR_NAME), connectorId);
        var publisherUserId = firstNonBlank(sourceDataAddress.getStringProperty(WarehouseDataSourceFactory.PUBLISHER_USER_ID));
        var publisherOrgId = firstNonBlank(sourceDataAddress.getStringProperty(WarehouseDataSourceFactory.PUBLISHER_ORG_ID));
        var ownerDeptId = firstNonBlank(sourceDataAddress.getStringProperty(WarehouseDataSourceFactory.OWNER_DEPT_ID));
        var httpMethod = firstNonBlank(sourceDataAddress.getStringProperty(WarehouseDataSourceFactory.QUERY_METHOD), "GET");
        var bodyTemplate = trimToNull(sourceDataAddress.getStringProperty(WarehouseDataSourceFactory.QUERY_BODY));
        var headers = extractInlineHeaders(sourceDataAddress);

        return Result.success(new WarehouseExecutionPlan(mode, requestId, assetId, null, endpoint, sql, tableName, queryParameters,
                httpMethod.toUpperCase(Locale.ROOT), bodyTemplate, headers, fileName, mediaType,
                intProperty(sourceDataAddress, WarehouseDataSourceFactory.TIMEOUT_SECONDS, 30),
                intProperty(sourceDataAddress, WarehouseDataSourceFactory.FETCH_SIZE, 500), rawQuery, nodeDid, transferType,
                rewardNodeAddress, rewardNodeDid, connectorId, connectorName, publisherUserId, publisherOrgId, ownerDeptId,
                sourceDataAddress.getStringProperty(WarehouseDataSourceFactory.JDBC_USER),
                sourceDataAddress.getStringProperty(WarehouseDataSourceFactory.JDBC_PASSWORD)));
    }

    private List<String> parseQueryParameters(String rawQueryParameters) {
        if (rawQueryParameters == null || rawQueryParameters.isBlank()) {
            return List.of();
        }

        List<String> parameters = new ArrayList<>();
        for (String token : rawQueryParameters.split("\\|", -1)) {
            parameters.add(token);
        }
        return parameters;
    }

    private Map<String, String> extractInlineHeaders(DataAddress sourceDataAddress) {
        Map<String, String> headers = new LinkedHashMap<>();
        sourceDataAddress.getProperties().forEach((key, value) -> {
            if (key.startsWith(WarehouseDataSourceFactory.HEADER_PREFIX) && value != null) {
                headers.put(key.substring(WarehouseDataSourceFactory.HEADER_PREFIX.length()), String.valueOf(value));
            }
        });
        return headers;
    }

    private boolean isSafeInlineSelect(String sql) {
        var normalized = " " + sql.toLowerCase(Locale.ROOT).replace('\n', ' ').replace('\r', ' ') + " ";
        if (!normalized.trim().startsWith("select")) {
            return false;
        }

        return INLINE_SQL_BANNED_TOKENS.stream().noneMatch(normalized::contains);
    }

    private int intProperty(DataAddress sourceDataAddress, String key, int defaultValue) {
        var value = trimToNull(sourceDataAddress.getStringProperty(key));
        if (value == null) {
            return defaultValue;
        }

        return Integer.parseInt(value);
    }

    private String firstNonBlank(String... values) {
        for (String value : values) {
            if (value != null && !value.isBlank()) {
                return value;
            }
        }
        return null;
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }

        var trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
