package org.tds.enterprise.foundation.integration.service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.tds.enterprise.domain.applicationform.infrastructure.persistence.repository.ApplicationFormRepository;
import org.tds.enterprise.domain.asset.infrastructure.persistence.repository.AssetRepository;
import org.tds.enterprise.domain.catalog.infrastructure.persistence.entity.CatalogAssetEntity;
import org.tds.enterprise.domain.catalog.infrastructure.persistence.repository.CatalogRepository;
import org.tds.enterprise.domain.portal.infrastructure.persistence.entity.AssetPublishOrderEntity;
import org.tds.enterprise.domain.portal.infrastructure.persistence.entity.DataApplicationOrderEntity;
import org.tds.enterprise.domain.portal.infrastructure.persistence.repository.PortalRepository;
import org.tds.enterprise.foundation.integration.config.IntegrationRetryProperties;
import org.tds.enterprise.foundation.integration.config.TdsIntegrationProperties;
import org.tds.enterprise.foundation.integration.context.TdsRequestContextBuilder;
import org.tds.enterprise.foundation.integration.retry.persistence.repository.IntegrationRetryTaskRepository;
import org.tds.enterprise.foundation.tenant.TenantContext;
import org.tds.sdk.TdsTypedSpaceClient;

/**
 * 审批后的底座编排服务。
 */
@Service
public class BusinessIntegrationOrchestrator {
    /**
     * 发布资产时优先使用 SDK 单测已经验证通过的最小上下文，
     * 先把联调链路跑通，再补充更复杂的 JSON-LD 策略语义。
     */
    private static final TdsTypedSpaceClient.JsonLdContext DEFAULT_CONTEXT = new TdsTypedSpaceClient.JsonLdContext(
            "https://w3id.org/edc/v0.0.1/ns/",
            "http://www.w3.org/ns/odrl/2/",
            null,
            null);

    /**
     * 当前本地底座默认使用的 Provider 参与方标识。
     */
    private static final String DEFAULT_PROVIDER_PARTICIPANT_ID = "tds-provider-participant";

    /**
     * 本地联调阶段先把 PUSH 传输投递到固定地址，
     * 真实业务系统接入后再替换成企业接收服务。
     */
    private static final String DEFAULT_TRANSFER_PUSH_URL = "http://receiver:9000/push";

    private final PortalRepository portalRepository;
    private final AssetRepository assetRepository;
    private final CatalogRepository catalogRepository;
    private final ApplicationFormRepository applicationFormRepository;
    private final TdsAssetPublishIntegrationService assetPublishIntegrationService;
    private final TdsExchangeIntegrationService exchangeIntegrationService;
    private final WalletSettlementCoordinator walletSettlementCoordinator;
    private final TdsRequestContextBuilder requestContextBuilder;
    private final IntegrationRetryTaskRepository integrationRetryTaskRepository;
    private final IntegrationRetryProperties integrationRetryProperties;
    private final TdsIntegrationProperties tdsIntegrationProperties;

    public BusinessIntegrationOrchestrator(
            PortalRepository portalRepository,
            AssetRepository assetRepository,
            CatalogRepository catalogRepository,
            ApplicationFormRepository applicationFormRepository,
            TdsAssetPublishIntegrationService assetPublishIntegrationService,
            TdsExchangeIntegrationService exchangeIntegrationService,
            WalletSettlementCoordinator walletSettlementCoordinator,
            TdsRequestContextBuilder requestContextBuilder,
            IntegrationRetryTaskRepository integrationRetryTaskRepository,
            IntegrationRetryProperties integrationRetryProperties,
            TdsIntegrationProperties tdsIntegrationProperties) {
        this.portalRepository = portalRepository;
        this.assetRepository = assetRepository;
        this.catalogRepository = catalogRepository;
        this.applicationFormRepository = applicationFormRepository;
        this.assetPublishIntegrationService = assetPublishIntegrationService;
        this.exchangeIntegrationService = exchangeIntegrationService;
        this.walletSettlementCoordinator = walletSettlementCoordinator;
        this.requestContextBuilder = requestContextBuilder;
        this.integrationRetryTaskRepository = integrationRetryTaskRepository;
        this.integrationRetryProperties = integrationRetryProperties;
        this.tdsIntegrationProperties = tdsIntegrationProperties;
    }

    public IntegrationExecutionResult publishApprovedOrder(AssetPublishOrderEntity order, TenantContext operatorContext) {
        return publishApprovedOrder(order, operatorContext, true);
    }

    public IntegrationExecutionResult startApprovedExchange(DataApplicationOrderEntity order, TenantContext operatorContext) {
        return startApprovedExchange(order, operatorContext, true);
    }

    public IntegrationExecutionResult retryPublishOrder(String publishOrderNo) {
        var order = portalRepository.findPublishOrderEntity(publishOrderNo);
        if (order == null) {
            return new IntegrationExecutionResult(false, "NOT_FOUND", "未找到待补偿的发布单", "未找到发布单");
        }
        return publishApprovedOrder(order, null, false);
    }

    public IntegrationExecutionResult retryStartExchange(String applicationOrderNo) {
        var order = portalRepository.findApplicationOrderEntity(applicationOrderNo);
        if (order == null) {
            return new IntegrationExecutionResult(false, "NOT_FOUND", "未找到待补偿的申请单", "未找到申请单");
        }
        return startApprovedExchange(order, null, false);
    }

    private IntegrationExecutionResult publishApprovedOrder(
            AssetPublishOrderEntity order,
            TenantContext operatorContext,
            boolean enqueueRetryTask) {
        var context = buildExecutionContext(
                order.getTenantId(),
                order.getOrgId(),
                operatorContext == null ? null : operatorContext.userId(),
                operatorContext == null ? null : operatorContext.displayName());
        var assetId = StringUtils.hasText(order.getAssetId()) ? order.getAssetId() : "asset-" + normalizeCode(order.getPublishOrderNo());
        var policyId = "policy-" + normalizeCode(order.getPublishOrderNo());
        var contractDefinitionId = "contract-" + normalizeCode(order.getPublishOrderNo());
        var request = new TdsTypedSpaceClient.PublishDataOfferingRequest(
                new TdsTypedSpaceClient.AssetUpsertRequest(
                        assetId,
                        new TdsTypedSpaceClient.AssetProperties(
                                order.getAssetName(),
                                null,
                                null,
                                null,
                                null,
                                null,
                                null,
                                null,
                                null,
                                null),
                        new TdsTypedSpaceClient.AssetDataAddress(
                                "HttpData",
                                null,
                                null,
                                null,
                                null,
                                null,
                                null,
                                null,
                                null),
                        null,
                        DEFAULT_CONTEXT),
                new TdsTypedSpaceClient.PolicyDefinitionRequest(
                        policyId,
                        new TdsTypedSpaceClient.Policy(
                                null,
                                "odrl:Set",
                                null,
                                null,
                                null,
                                null,
                                null),
                        DEFAULT_CONTEXT),
                List.of(new TdsTypedSpaceClient.ContractDefinitionRequest(
                        contractDefinitionId,
                        policyId,
                        policyId,
                        List.of(new TdsTypedSpaceClient.AssetSelectorCriterion(
                                "https://w3id.org/edc/v0.0.1/ns/id",
                                "=",
                                assetId)),
                        DEFAULT_CONTEXT)));
        try {
            var response = assetPublishIntegrationService.publishDataOffering(
                    requestContextBuilder.build(context),
                    order.getPublishOrderNo(),
                    request);
            var contractIds = response.contractDefinitionIds() == null ? null : String.join(",", response.contractDefinitionIds());
            portalRepository.updatePublishIntegrationResult(
                    order.getPublishOrderNo(),
                    "已发布",
                    "SUCCESS",
                    response.assetId(),
                    response.policyId(),
                    contractIds,
                    null);
            assetRepository.savePublishSnapshot(order.getPublishOrderNo(), buildPublishSnapshot(response));
            return new IntegrationExecutionResult(true, "SUCCESS", "底座资产发布成功", null);
        } catch (RuntimeException exception) {
            var errorMessage = trimMessage(exception.getMessage());
            if (isAlreadyPublishedConflict(errorMessage, assetId)) {
                var resolvedAssetId = firstNonBlank(order.getAssetId(), assetId);
                var resolvedPolicyId = firstNonBlank(order.getPolicyId(), policyId);
                var resolvedContractIds = firstNonBlank(order.getContractDefinitionIds(), contractDefinitionId);
                portalRepository.updatePublishIntegrationResult(
                        order.getPublishOrderNo(),
                        "已发布",
                        "SUCCESS",
                        resolvedAssetId,
                        resolvedPolicyId,
                        resolvedContractIds,
                        null);
                assetRepository.savePublishSnapshot(
                        order.getPublishOrderNo(),
                        buildPublishSnapshot(resolvedAssetId, resolvedPolicyId, resolvedContractIds));
                return new IntegrationExecutionResult(true, "SUCCESS", "底座对象已存在，按幂等成功回写", null);
            }
            portalRepository.updatePublishIntegrationResult(
                    order.getPublishOrderNo(),
                    "待底座重试",
                    "FAILED",
                    order.getAssetId(),
                    order.getPolicyId(),
                    order.getContractDefinitionIds(),
                    errorMessage);
            if (enqueueRetryTask) {
                integrationRetryTaskRepository.saveOrUpdatePending(
                        "ASSET_PUBLISH_RETRY",
                        "ASSET_PUBLISH",
                        order.getPublishOrderNo(),
                        "publishOrderNo=" + order.getPublishOrderNo(),
                        errorMessage,
                        integrationRetryProperties.getMaxRetryCount(),
                        LocalDateTime.now().plusSeconds(integrationRetryProperties.getRetryDelaySeconds()));
            }
            return new IntegrationExecutionResult(false, "RETRY_PENDING", "底座发布失败，已进入补偿队列", errorMessage);
        }
    }

    private IntegrationExecutionResult startApprovedExchange(
            DataApplicationOrderEntity order,
            TenantContext operatorContext,
            boolean enqueueRetryTask) {
        var context = buildExecutionContext(
                order.getTenantId(),
                order.getOrgId(),
                operatorContext == null ? null : operatorContext.userId(),
                operatorContext == null ? null : operatorContext.displayName());
        var assetId = resolveAssetId(order);
        var usagePurpose = resolveUsagePurpose(order);
        var request = new TdsTypedSpaceClient.DataExchangeStartRequest(
                null,
                new TdsTypedSpaceClient.NegotiationRequest(
                        tdsIntegrationProperties.getConnectorAddress(),
                        tdsIntegrationProperties.getProviderDid(),
                        tdsIntegrationProperties.getProviderDid(),
                        DEFAULT_PROVIDER_PARTICIPANT_ID,
                        tdsIntegrationProperties.getProtocol(),
                        resolveOfferId(order, assetId),
                        assetId,
                        null,
                        List.of(new TdsTypedSpaceClient.NegotiationPermission(
                                "use",
                                assetId,
                                null)),
                        null,
                        null,
                        null,
                        null),
                new TdsTypedSpaceClient.TransferRequest(
                        assetId,
                        null,
                        tdsIntegrationProperties.getConnectorAddress(),
                        null,
                        null,
                        null,
                        tdsIntegrationProperties.getProtocol(),
                        "HttpData-PUSH",
                        DEFAULT_TRANSFER_PUSH_URL,
                        null,
                        null,
                        context.userId(),
                        context.orgId(),
                        order.getApprovalTicket(),
                        usagePurpose),
                new TdsTypedSpaceClient.BusinessTransferRequest(
                        null,
                        null,
                        assetId,
                        "enterprise-space-app",
                        "Enterprise Space App",
                        valueOrNull(order.getApplicant()),
                        valueOrNull(order.getOrgId()),
                        null,
                        context.userId(),
                        context.orgId(),
                        order.getApprovalTicket(),
                        usagePurpose,
                        tdsIntegrationProperties.getProviderDid()),
                Boolean.TRUE,
                30L,
                1000L);
        try {
            var response = exchangeIntegrationService.startDataExchange(
                    requestContextBuilder.build(context),
                    order.getApplicationOrderNo(),
                    request);
            var summary = "已发起底座交换 negotiationId=%s transferId=%s".formatted(
                    valueOrDash(response.negotiationId()),
                    valueOrDash(response.transferId()));
            var executionStatus = "交换中";
            portalRepository.updateApplicationIntegrationResult(
                    order.getApplicationOrderNo(),
                    executionStatus,
                    summary,
                    assetId,
                    response.negotiationId(),
                    response.contractAgreementId(),
                    response.transferId());
            applicationFormRepository.updateExecutionRecord(order.getApplicationOrderNo(), executionStatus, summary, null);
            order.setAssetId(assetId);
            order.setNegotiationId(response.negotiationId());
            order.setContractId(response.contractAgreementId());
            order.setTransferId(response.transferId());
            var settlementResult = walletSettlementCoordinator.settleApplicationExchange(order, context, true);
            var finalSummary = settlementResult.success()
                    ? summary + "；钱包结算已触发"
                    : summary + "；钱包结算已进入补偿";
            return new IntegrationExecutionResult(true, executionStatus, finalSummary, null);
        } catch (RuntimeException exception) {
            var errorMessage = trimMessage(exception.getMessage());
            var summary = "底座交换发起失败，已进入补偿队列";
            portalRepository.updateApplicationIntegrationResult(
                    order.getApplicationOrderNo(),
                    "待交换重试",
                    summary,
                    assetId,
                    order.getNegotiationId(),
                    order.getContractId(),
                    order.getTransferId());
            applicationFormRepository.updateExecutionRecord(order.getApplicationOrderNo(), "FAILED", summary, errorMessage);
            if (enqueueRetryTask) {
                integrationRetryTaskRepository.saveOrUpdatePending(
                        "EXCHANGE_START_RETRY",
                        "DATA_APPLICATION",
                        order.getApplicationOrderNo(),
                        "applicationOrderNo=" + order.getApplicationOrderNo(),
                        errorMessage,
                        integrationRetryProperties.getMaxRetryCount(),
                        LocalDateTime.now().plusSeconds(integrationRetryProperties.getRetryDelaySeconds()));
            }
            return new IntegrationExecutionResult(false, "RETRY_PENDING", summary, errorMessage);
        }
    }

    private TenantContext buildExecutionContext(String tenantId, String orgId, String userId, String displayName) {
        return new TenantContext(
                "retry-" + UUID.randomUUID(),
                tenantId,
                orgId,
                StringUtils.hasText(userId) ? userId : "system",
                List.of("ROLE_PLATFORM_ADMIN"),
                "SYSTEM",
                "system",
                StringUtils.hasText(displayName) ? displayName : "系统补偿任务",
                true);
    }

    private String resolveAssetId(DataApplicationOrderEntity order) {
        if (StringUtils.hasText(order.getAssetId())) {
            return order.getAssetId();
        }
        return catalogRepository.findByAssetName(order.getAssetName())
                .map(CatalogAssetEntity::getAssetId)
                .orElseGet(() -> "asset-" + normalizeCode(order.getApplicationOrderNo()));
    }

    /**
     * 目录缓存当前还没正式落 offerId 字段，先用统一命名规则兜底。
     */
    private String resolveOfferId(DataApplicationOrderEntity order, String assetId) {
        if (StringUtils.hasText(order.getContractId())) {
            return order.getContractId();
        }
        return assetId + "-offer";
    }

    /**
     * 申请单主表还没单独沉淀 purpose 字段时，先用数据范围承接用途语义。
     */
    private String resolveUsagePurpose(DataApplicationOrderEntity order) {
        if (StringUtils.hasText(order.getDataScope())) {
            return order.getDataScope();
        }
        return order.getAssetName();
    }

    private String buildPublishSnapshot(TdsTypedSpaceClient.PublishDataOfferingResponse response) {
        return buildPublishSnapshot(
                response.assetId(),
                response.policyId(),
                response.contractDefinitionIds() == null ? null : String.join(",", response.contractDefinitionIds()));
    }

    private String buildPublishSnapshot(String assetId, String policyId, String contractDefinitionIds) {
        return """
                {"assetId":"%s","policyId":"%s","contractDefinitionIds":"%s"}
                """.formatted(
                valueOrDash(assetId),
                valueOrDash(policyId),
                valueOrDash(contractDefinitionIds));
    }

    private String normalizeCode(String businessId) {
        return businessId == null ? UUID.randomUUID().toString().substring(0, 8) : businessId.toLowerCase().replaceAll("[^a-z0-9]+", "-");
    }

    private String trimMessage(String message) {
        if (!StringUtils.hasText(message)) {
            return "未返回明确错误，请检查底座连接状态";
        }
        return message.length() > 480 ? message.substring(0, 480) : message;
    }

    private String valueOrDash(String value) {
        return StringUtils.hasText(value) ? value : "-";
    }

    private String valueOrNull(String value) {
        return StringUtils.hasText(value) ? value : null;
    }

    /**
     * 当底座返回“资产已存在”时，说明重复审批或补偿已经命中同一个幂等对象，
     * 这里直接按成功回写，避免本地状态被误打回失败。
     */
    private boolean isAlreadyPublishedConflict(String errorMessage, String assetId) {
        return StringUtils.hasText(errorMessage)
                && errorMessage.contains("ObjectConflict")
                && errorMessage.contains("already exists")
                && (!StringUtils.hasText(assetId) || errorMessage.contains(assetId));
    }

    private String firstNonBlank(String firstValue, String secondValue) {
        return StringUtils.hasText(firstValue) ? firstValue : secondValue;
    }
}
