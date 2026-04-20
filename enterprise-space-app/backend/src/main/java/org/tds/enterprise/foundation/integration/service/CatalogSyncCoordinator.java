package org.tds.enterprise.foundation.integration.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.tds.enterprise.domain.asset.contract.vo.CatalogSyncRecordVO;
import org.tds.enterprise.domain.asset.infrastructure.persistence.repository.AssetRepository;
import org.tds.enterprise.domain.catalog.contract.dto.CatalogAssetSyncDTO;
import org.tds.enterprise.domain.catalog.contract.dto.CatalogFieldSyncDTO;
import org.tds.enterprise.domain.catalog.contract.dto.CatalogPolicySyncDTO;
import org.tds.enterprise.domain.catalog.infrastructure.persistence.repository.CatalogRepository;
import org.tds.enterprise.foundation.integration.config.IntegrationRetryProperties;
import org.tds.enterprise.foundation.integration.config.TdsIntegrationProperties;
import org.tds.enterprise.foundation.integration.context.TdsRequestContextBuilder;
import org.tds.enterprise.foundation.integration.retry.persistence.repository.IntegrationRetryTaskRepository;
import org.tds.enterprise.foundation.tenant.TenantContext;
import org.tds.sdk.TdsTypedSpaceClient;

/**
 * 可信数据空间目录同步编排服务。
 */
@Service
public class CatalogSyncCoordinator {
    private static final String RETRY_TASK_TYPE = "CATALOG_SYNC_RETRY";
    private static final String RETRY_BUSINESS_ID = "CATALOG_SYNC";

    private final TdsCatalogIntegrationService catalogIntegrationService;
    private final TdsRequestContextBuilder requestContextBuilder;
    private final TdsIntegrationProperties tdsIntegrationProperties;
    private final IntegrationRetryTaskRepository integrationRetryTaskRepository;
    private final IntegrationRetryProperties integrationRetryProperties;
    private final CatalogRepository catalogRepository;
    private final AssetRepository assetRepository;
    private final ObjectMapper objectMapper;

    public CatalogSyncCoordinator(
            TdsCatalogIntegrationService catalogIntegrationService,
            TdsRequestContextBuilder requestContextBuilder,
            TdsIntegrationProperties tdsIntegrationProperties,
            IntegrationRetryTaskRepository integrationRetryTaskRepository,
            IntegrationRetryProperties integrationRetryProperties,
            CatalogRepository catalogRepository,
            AssetRepository assetRepository,
            ObjectMapper objectMapper) {
        this.catalogIntegrationService = catalogIntegrationService;
        this.requestContextBuilder = requestContextBuilder;
        this.tdsIntegrationProperties = tdsIntegrationProperties;
        this.integrationRetryTaskRepository = integrationRetryTaskRepository;
        this.integrationRetryProperties = integrationRetryProperties;
        this.catalogRepository = catalogRepository;
        this.assetRepository = assetRepository;
        this.objectMapper = objectMapper;
    }

    public CatalogSyncRecordVO syncCatalog(String syncType, TenantContext operatorContext, boolean enqueueRetryTask) {
        var effectiveSyncType = StringUtils.hasText(syncType) ? syncType : "INCREMENT";
        var context = operatorContext == null ? buildSystemContext() : operatorContext;
        try {
            var response = catalogIntegrationService.requestCatalog(
                    requestContextBuilder.build(context),
                    RETRY_BUSINESS_ID,
                    buildCatalogRequest());
            var assets = toSyncAssets(response);
            var syncedCount = catalogRepository.upsertSyncedAssets(assets);
            return assetRepository.recordCatalogSync(
                    effectiveSyncType,
                    "SUCCESS",
                    "可信数据空间目录同步完成，同步资产 %d 条。".formatted(syncedCount));
        } catch (RuntimeException exception) {
            var errorMessage = trimMessage(exception.getMessage());
            if (enqueueRetryTask) {
                integrationRetryTaskRepository.saveOrUpdatePending(
                        RETRY_TASK_TYPE,
                        "CATALOG",
                        RETRY_BUSINESS_ID,
                        "syncType=" + effectiveSyncType,
                        errorMessage,
                        integrationRetryProperties.getMaxRetryCount(),
                        LocalDateTime.now().plusSeconds(integrationRetryProperties.getRetryDelaySeconds()));
            }
            return assetRepository.recordCatalogSync(
                    effectiveSyncType,
                    "FAILED",
                    "可信数据空间目录同步失败，已进入补偿队列：" + errorMessage);
        }
    }

    public IntegrationExecutionResult retryCatalogSync(String requestPayload) {
        var syncType = extractPayloadValue(requestPayload, "syncType", "RETRY");
        var record = syncCatalog(syncType, buildSystemContext(), false);
        if ("SUCCESS".equalsIgnoreCase(record.syncStatus())) {
            return new IntegrationExecutionResult(true, "SUCCESS", record.message(), null);
        }
        return new IntegrationExecutionResult(false, "FAILED", record.message(), record.message());
    }

    private TdsTypedSpaceClient.CatalogRequest buildCatalogRequest() {
        return new TdsTypedSpaceClient.CatalogRequest(
                tdsIntegrationProperties.getConnectorAddress(),
                "tds-provider",
                tdsIntegrationProperties.getProviderDid(),
                tdsIntegrationProperties.getProviderDid(),
                tdsIntegrationProperties.getConnectorDid(),
                tdsIntegrationProperties.getProtocol(),
                null);
    }

    private List<CatalogAssetSyncDTO> toSyncAssets(TdsTypedSpaceClient.CatalogResponse response) {
        if (response == null || response.datasets() == null) {
            return List.of();
        }
        var result = new ArrayList<CatalogAssetSyncDTO>();
        for (var dataset : response.datasets()) {
            if (dataset == null) {
                continue;
            }
            var properties = dataset.properties();
            var assetId = firstNonBlank(dataset.id(), "tds-asset-" + UUID.randomUUID().toString().substring(0, 8));
            var contentType = properties == null ? null : properties.contentType();
            var connectorName = properties == null ? null : properties.connectorName();
            result.add(new CatalogAssetSyncDTO(
                    assetId,
                    firstNonBlank(properties == null ? null : properties.name(), assetId),
                    deriveThemeDomain(contentType),
                    firstNonBlank(connectorName, tdsIntegrationProperties.getProviderDid()),
                    "外部目录",
                    "AVAILABLE",
                    firstNonBlank(properties == null ? null : properties.description(), "来自可信数据空间目录同步。"),
                    buildFields(assetId, properties, dataset.distribution()),
                    buildPolicies(dataset.odrlPolicy())));
        }
        return result;
    }

    private List<CatalogFieldSyncDTO> buildFields(
            String assetId,
            TdsTypedSpaceClient.CatalogAssetProperties properties,
            List<TdsTypedSpaceClient.CatalogDistribution> distributions) {
        var fields = new ArrayList<CatalogFieldSyncDTO>();
        fields.add(new CatalogFieldSyncDTO("资产编号", "STRING", "L1", false, assetId, 10));
        if (properties != null && StringUtils.hasText(properties.contentType())) {
            fields.add(new CatalogFieldSyncDTO("内容类型", "STRING", "L1", true, properties.contentType(), 20));
        }
        if (properties != null && StringUtils.hasText(properties.connectorId())) {
            fields.add(new CatalogFieldSyncDTO("连接器编号", "STRING", "L1", true, properties.connectorId(), 30));
        }
        if (properties != null && StringUtils.hasText(properties.publisherOrgId())) {
            fields.add(new CatalogFieldSyncDTO("发布机构", "STRING", "L1", true, properties.publisherOrgId(), 40));
        }
        if (distributions != null && !distributions.isEmpty()) {
            var distribution = distributions.get(0);
            var accessService = distribution.accessService();
            fields.add(new CatalogFieldSyncDTO(
                    "分发方式",
                    "STRING",
                    "L1",
                    true,
                    firstNonBlank(distribution.type(), distribution.format()),
                    50));
            if (accessService != null && StringUtils.hasText(accessService.endpointType())) {
                fields.add(new CatalogFieldSyncDTO("访问服务类型", "STRING", "L1", true, accessService.endpointType(), 60));
            }
        }
        return fields;
    }

    private List<CatalogPolicySyncDTO> buildPolicies(TdsTypedSpaceClient.Policy policy) {
        if (policy == null) {
            return List.of(new CatalogPolicySyncDTO(
                    "ODRL 策略",
                    "未返回",
                    "底座目录未返回可解析的 ODRL 策略，申请时仍会走本地审批。",
                    null));
        }
        var policies = new ArrayList<CatalogPolicySyncDTO>();
        policies.add(new CatalogPolicySyncDTO(
                "策略编号",
                firstNonBlank(policy.id(), "-"),
                "可信数据空间返回的 ODRL Policy 标识。",
                toJson(policy)));
        policies.add(new CatalogPolicySyncDTO(
                "策略类型",
                firstNonBlank(policy.type(), "odrl:Set"),
                "可信数据空间返回的 ODRL Policy 类型。",
                null));
        policies.add(new CatalogPolicySyncDTO(
                "许可数量",
                String.valueOf(policy.permission() == null ? 0 : policy.permission().size()),
                "ODRL permission 数量，用于快速判断可用约束复杂度。",
                null));
        var constraintSummary = summarizeConstraints(policy.permission());
        if (StringUtils.hasText(constraintSummary)) {
            policies.add(new CatalogPolicySyncDTO("约束摘要", constraintSummary, "从 ODRL constraint 中提取的业务可读摘要。", null));
        }
        return policies;
    }

    private String summarizeConstraints(List<TdsTypedSpaceClient.PolicyPermission> permissions) {
        if (permissions == null || permissions.isEmpty()) {
            return null;
        }
        return permissions.stream()
                .filter(permission -> permission.constraints() != null)
                .flatMap(permission -> permission.constraints().stream())
                .map(constraint -> "%s %s %s".formatted(
                        firstNonBlank(constraint.leftOperand(), "-"),
                        firstNonBlank(constraint.operator(), "-"),
                        firstNonBlank(constraint.rightOperand(), "-")))
                .limit(3)
                .reduce((left, right) -> left + "；" + right)
                .orElse(null);
    }

    private String deriveThemeDomain(String contentType) {
        if (!StringUtils.hasText(contentType)) {
            return "可信数据空间";
        }
        if (contentType.toLowerCase().contains("json")) {
            return "JSON 数据集";
        }
        if (contentType.toLowerCase().contains("csv")) {
            return "CSV 数据集";
        }
        return "外部数据集";
    }

    private TenantContext buildSystemContext() {
        return new TenantContext(
                "catalog-sync-" + UUID.randomUUID(),
                "tenant-platform",
                "org-platform",
                "system",
                List.of("ROLE_PLATFORM_ADMIN"),
                "SYSTEM",
                "system",
                "系统目录同步",
                true);
    }

    private String extractPayloadValue(String payload, String key, String defaultValue) {
        if (!StringUtils.hasText(payload)) {
            return defaultValue;
        }
        for (var item : payload.split(",")) {
            var pair = item.split("=", 2);
            if (pair.length == 2 && key.equals(pair[0].trim()) && StringUtils.hasText(pair[1].trim())) {
                return pair[1].trim();
            }
        }
        return defaultValue;
    }

    private String toJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException exception) {
            return null;
        }
    }

    private String trimMessage(String message) {
        if (!StringUtils.hasText(message)) {
            return "未返回明确错误，请检查可信数据空间底座连接状态";
        }
        return message.length() > 480 ? message.substring(0, 480) : message;
    }

    private String firstNonBlank(String first, String second) {
        return StringUtils.hasText(first) ? first : second;
    }
}
