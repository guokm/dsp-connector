package org.tds.warehouse;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.eclipse.edc.spi.monitor.Monitor;
import org.eclipse.edc.spi.result.ServiceResult;
import org.tds.notary.audit.MyBatisAuditService;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/**
 * 管理数仓查询模板的统一入口。
 * 运行时优先读取数据库表，便于运营在线维护；properties 文件保留做启动种子和兜底只读源。
 */
public class WarehouseTemplateService {
    private static final TypeReference<LinkedHashMap<String, String>> STRING_MAP =
            new TypeReference<>() {
            };

    private final Monitor monitor;
    private final MyBatisAuditService auditService;
    private final boolean writeEnabled;
    private final WarehouseTemplateRegistry fallbackRegistry;
    private final ObjectMapper objectMapper;

    public WarehouseTemplateService(Monitor monitor, MyBatisAuditService auditService, boolean writeEnabled,
            WarehouseTemplateRegistry fallbackRegistry) {
        this.monitor = monitor;
        this.auditService = auditService;
        this.writeEnabled = writeEnabled;
        this.fallbackRegistry = fallbackRegistry == null ? WarehouseTemplateRegistry.empty() : fallbackRegistry;
        this.objectMapper = new ObjectMapper().findAndRegisterModules();
    }

    public boolean isWritable() {
        return writeEnabled && auditService != null && auditService.isInitialized();
    }

    public Optional<WarehouseQueryTemplate> findActiveTemplate(String templateId) {
        var normalizedTemplateId = trimToNull(templateId);
        if (normalizedTemplateId == null) {
            return Optional.empty();
        }

        if (isWritable()) {
            var record = auditService.findActiveWarehouseTemplate(normalizedTemplateId);
            if (record != null) {
                try {
                    return Optional.of(toTemplate(record));
                } catch (IllegalArgumentException exception) {
                    monitor.warning("Warehouse template '" + normalizedTemplateId
                            + "' exists in DB but is invalid, fallback to properties file: " + exception.getMessage());
                }
            }
        }

        return fallbackRegistry.findTemplate(normalizedTemplateId)
                .filter(WarehouseQueryTemplate::enabled);
    }

    public List<WarehouseTemplateRecord> listTemplates(String keyword, boolean includeDisabled, int limit) {
        var resolvedLimit = Math.max(1, limit);
        if (isWritable()) {
            return auditService.findWarehouseTemplates(keyword, includeDisabled, resolvedLimit).stream()
                    .map(this::decorateDatabaseRecord)
                    .toList();
        }

        var normalizedKeyword = trimToNull(keyword);
        return fallbackRegistry.templates().stream()
                .filter(template -> includeDisabled || template.enabled())
                .filter(template -> matchesKeyword(template, normalizedKeyword))
                .limit(resolvedLimit)
                .map(this::fromFallbackTemplate)
                .toList();
    }

    public WarehouseTemplateRecord getTemplate(String templateId) {
        var normalizedTemplateId = trimToNull(templateId);
        if (normalizedTemplateId == null) {
            return null;
        }

        if (isWritable()) {
            var record = auditService.findWarehouseTemplate(normalizedTemplateId);
            if (record != null) {
                return decorateDatabaseRecord(record);
            }
        }

        return fallbackRegistry.findTemplate(normalizedTemplateId)
                .map(this::fromFallbackTemplate)
                .orElse(null);
    }

    public ServiceResult<WarehouseTemplateRecord> upsertTemplate(WarehouseTemplateRecord request) {
        if (!isWritable()) {
            return ServiceResult.unexpected("Warehouse template table is unavailable. Enable MySQL audit persistence to edit templates online.");
        }
        if (request == null) {
            return ServiceResult.badRequest("warehouse template request is required");
        }

        var now = Instant.now().toString();
        var templateId = trimToNull(request.getTemplateId());
        if (templateId == null) {
            return ServiceResult.badRequest("templateId is required");
        }

        var existing = auditService.findWarehouseTemplate(templateId);
        var target = existing != null ? existing : new WarehouseTemplateRecord();
        if (existing == null) {
            target.setCreateTime(now);
        }

        target.setTemplateId(templateId);
        target.setName(defaultBlank(request.getName()));
        target.setDescription(defaultBlank(request.getDescription()));
        target.setMode(normalizeUpper(request.getMode(), "HTTP"));
        target.setEndpoint(defaultBlank(trimToNull(request.getEndpoint())));
        target.setSqlText(defaultBlank(trimToNull(request.getSqlText())));
        target.setTableName(defaultBlank(trimToNull(request.getTableName())));
        target.setHttpMethod(normalizeUpper(request.getHttpMethod(), "GET"));
        target.setBodyTemplate(defaultBlank(trimToNull(request.getBodyTemplate())));
        target.setHeadersJson(normalizeHeadersJson(request.getHeadersJson()));
        target.setFileName(defaultBlank(trimToNull(request.getFileName())));
        target.setMediaType(defaultBlank(trimToNull(request.getMediaType())));
        target.setTimeoutSeconds(firstPositive(request.getTimeoutSeconds(), 30));
        target.setFetchSize(firstPositive(request.getFetchSize(), 500));
        target.setNodeDid(defaultBlank(trimToNull(request.getNodeDid())));
        target.setTransferType(normalizeUpper(request.getTransferType(), "OUT"));
        target.setParameterExample(defaultBlank(trimToNull(request.getParameterExample())));
        target.setParameterDescription(defaultBlank(trimToNull(request.getParameterDescription())));
        target.setEnabled(request.getEnabled() == null || request.getEnabled());
        target.setUpdateTime(now);

        try {
            target.setHeaders(parseHeaders(target.getHeadersJson()));
            toTemplate(target);
        } catch (IllegalArgumentException exception) {
            return ServiceResult.badRequest(exception.getMessage());
        }

        if (existing == null) {
            auditService.insertWarehouseTemplate(target);
        } else {
            auditService.updateWarehouseTemplate(target);
        }
        return ServiceResult.success(decorateDatabaseRecord(target));
    }

    public ServiceResult<Map<String, Object>> bootstrapDefaults() {
        if (!isWritable()) {
            return ServiceResult.unexpected("Warehouse template table is unavailable. Enable MySQL audit persistence to bootstrap defaults.");
        }

        int seeded = 0;
        int skipped = 0;
        for (var template : fallbackRegistry.templates()) {
            if (auditService.findWarehouseTemplate(template.id()) != null) {
                skipped++;
                continue;
            }

            var record = new WarehouseTemplateRecord();
            applyTemplate(record, template);
            record.setTemplateId(template.id());
            record.setCreateTime(Instant.now().toString());
            record.setUpdateTime(record.getCreateTime());
            auditService.insertWarehouseTemplate(record);
            seeded++;
        }

        return ServiceResult.success(Map.of(
                "seeded", seeded,
                "skipped", skipped,
                "writable", true,
                "fallbackTemplateCount", fallbackRegistry.templates().size()));
    }

    public void bootstrapDefaultsIfEmpty() {
        if (!isWritable()) {
            return;
        }
        if (auditService.countWarehouseTemplates() > 0) {
            return;
        }

        var result = bootstrapDefaults();
        if (result.succeeded()) {
            monitor.info("Bootstrapped " + result.getContent().get("seeded")
                    + " warehouse template(s) from properties file into MySQL.");
        } else {
            monitor.warning("Failed to bootstrap warehouse templates: " + result.getFailureDetail());
        }
    }

    public ServiceResult<Boolean> deleteTemplate(String templateId) {
        if (!isWritable()) {
            return ServiceResult.unexpected("Warehouse template table is unavailable. Enable MySQL audit persistence to delete templates online.");
        }

        var normalizedTemplateId = trimToNull(templateId);
        if (normalizedTemplateId == null) {
            return ServiceResult.badRequest("templateId is required");
        }

        var deleted = auditService.deleteWarehouseTemplate(normalizedTemplateId);
        return deleted > 0
                ? ServiceResult.success(Boolean.TRUE)
                : ServiceResult.badRequest("No warehouse template found for templateId=" + normalizedTemplateId);
    }

    private WarehouseTemplateRecord decorateDatabaseRecord(WarehouseTemplateRecord record) {
        try {
            record.setHeaders(parseHeaders(record.getHeadersJson()));
        } catch (IllegalArgumentException exception) {
            monitor.warning("Failed to parse warehouse template headersJson for templateId=" + record.getTemplateId() + ": "
                    + exception.getMessage());
            record.setHeaders(Map.of());
        }
        record.setSource("DATABASE");
        record.setEditable(true);
        record.setEnabled(record.getEnabled() == null || record.getEnabled());
        return record;
    }

    private WarehouseTemplateRecord fromFallbackTemplate(WarehouseQueryTemplate template) {
        var record = new WarehouseTemplateRecord();
        applyTemplate(record, template);
        record.setSource("FILE_FALLBACK");
        record.setEditable(false);
        record.setCreateTime("");
        record.setUpdateTime("");
        return record;
    }

    private void applyTemplate(WarehouseTemplateRecord target, WarehouseQueryTemplate template) {
        target.setTemplateId(template.id());
        target.setMode(template.mode().name());
        target.setEndpoint(template.endpoint());
        target.setSqlText(defaultBlank(template.sql()));
        target.setTableName(defaultBlank(template.tableName()));
        target.setHttpMethod(template.httpMethod());
        target.setBodyTemplate(defaultBlank(template.bodyTemplate()));
        target.setHeaders(template.headers());
        target.setHeadersJson(serializeHeaders(template.headers()));
        target.setFileName(defaultBlank(template.fileName()));
        target.setMediaType(defaultBlank(template.mediaType()));
        target.setTimeoutSeconds(template.timeoutSeconds());
        target.setFetchSize(template.fetchSize());
        target.setNodeDid(defaultBlank(template.nodeDid()));
        target.setTransferType(defaultBlank(template.transferType()));
        target.setName(defaultBlank(template.name()));
        target.setDescription(defaultBlank(template.description()));
        target.setParameterExample(defaultBlank(template.parameterExample()));
        target.setParameterDescription(defaultBlank(template.parameterDescription()));
        target.setEnabled(template.enabled());
    }

    private WarehouseQueryTemplate toTemplate(WarehouseTemplateRecord record) {
        if (record == null) {
            throw new IllegalArgumentException("Warehouse template record is required");
        }

        var templateId = trimToNull(record.getTemplateId());
        if (templateId == null) {
            throw new IllegalArgumentException("templateId is required");
        }

        var modeValue = normalizeUpper(record.getMode(), "HTTP");
        final WarehouseQueryMode mode;
        try {
            mode = WarehouseQueryMode.valueOf(modeValue);
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException("mode must be one of HTTP/JDBC");
        }

        var endpoint = trimToNull(record.getEndpoint());
        if (endpoint == null) {
            throw new IllegalArgumentException("endpoint is required");
        }

        var sqlText = trimToNull(record.getSqlText());
        var tableName = trimToNull(record.getTableName());
        if (mode == WarehouseQueryMode.JDBC && sqlText == null && tableName == null) {
            throw new IllegalArgumentException("JDBC template requires sqlText or tableName");
        }

        return new WarehouseQueryTemplate(
                templateId,
                trimToNull(record.getName()),
                trimToNull(record.getDescription()),
                mode,
                endpoint,
                sqlText,
                tableName,
                normalizeUpper(record.getHttpMethod(), "GET"),
                trimToNull(record.getBodyTemplate()),
                parseHeaders(record.getHeadersJson()),
                trimToNull(record.getFileName()),
                trimToNull(record.getMediaType()),
                firstPositive(record.getTimeoutSeconds(), 30),
                firstPositive(record.getFetchSize(), 500),
                trimToNull(record.getNodeDid()),
                normalizeUpper(record.getTransferType(), "OUT"),
                trimToNull(record.getParameterExample()),
                trimToNull(record.getParameterDescription()),
                record.getEnabled() == null || record.getEnabled());
    }

    private Map<String, String> parseHeaders(String rawJson) {
        var normalized = trimToNull(rawJson);
        if (normalized == null) {
            return Map.of();
        }

        try {
            var parsed = objectMapper.readValue(normalized, STRING_MAP);
            Map<String, String> headers = new LinkedHashMap<>();
            parsed.forEach((key, value) -> {
                var normalizedKey = trimToNull(key);
                var normalizedValue = trimToNull(value);
                if (normalizedKey != null && normalizedValue != null) {
                    headers.put(normalizedKey, normalizedValue);
                }
            });
            return headers;
        } catch (JsonProcessingException exception) {
            throw new IllegalArgumentException("headersJson must be a valid JSON object");
        }
    }

    private String normalizeHeadersJson(String rawJson) {
        var normalized = trimToNull(rawJson);
        if (normalized == null) {
            return "";
        }
        return serializeHeaders(parseHeaders(normalized));
    }

    private String serializeHeaders(Map<String, String> headers) {
        if (headers == null || headers.isEmpty()) {
            return "";
        }
        try {
            return objectMapper.writeValueAsString(new LinkedHashMap<>(headers));
        } catch (JsonProcessingException exception) {
            return "";
        }
    }

    private boolean matchesKeyword(WarehouseQueryTemplate template, String keyword) {
        if (keyword == null) {
            return true;
        }
        return contains(template.id(), keyword)
                || contains(template.name(), keyword)
                || contains(template.description(), keyword)
                || contains(template.endpoint(), keyword)
                || contains(template.fileName(), keyword)
                || contains(template.tableName(), keyword);
    }

    private boolean contains(String value, String keyword) {
        return value != null && value.toLowerCase(Locale.ROOT).contains(keyword.toLowerCase(Locale.ROOT));
    }

    private int firstPositive(Integer value, int defaultValue) {
        return value == null || value <= 0 ? defaultValue : value;
    }

    private String normalizeUpper(String value, String defaultValue) {
        var normalized = trimToNull(value);
        return normalized == null ? defaultValue : normalized.toUpperCase(Locale.ROOT);
    }

    private String defaultBlank(String value) {
        return value == null ? "" : value;
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        var trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
