package org.tds.enterprise.foundation.integration.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.ArrayList;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.tds.enterprise.domain.asset.infrastructure.persistence.entity.AssetDeliveryConfigEntity;
import org.tds.enterprise.domain.asset.infrastructure.persistence.mapper.AssetDeliveryConfigMapper;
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
    private static final String DEFAULT_POLICY_TEMPLATE_CODE = "POLICY_STANDARD_INTERNAL";
    private static final String STRICT_POLICY_TEMPLATE_CODE = "POLICY_STRICT_CONTROL";
    private static final String DEFAULT_CONTRACT_TEMPLATE_CODE = "CONTRACT_EXCHANGE_DEFAULT";

    /**
     * 发布资产时优先使用 SDK 单测已经验证通过的最小上下文，
     * 先把联调链路跑通，再补充更复杂的 JSON-LD 策略语义。
     */
    private static final TdsTypedSpaceClient.JsonLdContext DEFAULT_CONTEXT = new TdsTypedSpaceClient.JsonLdContext(
            "https://w3id.org/edc/v0.0.1/ns/",
            "http://www.w3.org/ns/odrl/2/",
            null,
            null);

    private final PortalRepository portalRepository;
    private final AssetRepository assetRepository;
    private final AssetDeliveryConfigMapper assetDeliveryConfigMapper;
    private final CatalogRepository catalogRepository;
    private final ApplicationFormRepository applicationFormRepository;
    private final TdsAssetPublishIntegrationService assetPublishIntegrationService;
    private final TdsExchangeIntegrationService exchangeIntegrationService;
    private final WalletSettlementCoordinator walletSettlementCoordinator;
    private final TdsRequestContextBuilder requestContextBuilder;
    private final IntegrationRetryTaskRepository integrationRetryTaskRepository;
    private final IntegrationRetryProperties integrationRetryProperties;
    private final TdsIntegrationProperties tdsIntegrationProperties;
    private final ObjectMapper objectMapper;

    public BusinessIntegrationOrchestrator(
            PortalRepository portalRepository,
            AssetRepository assetRepository,
            AssetDeliveryConfigMapper assetDeliveryConfigMapper,
            CatalogRepository catalogRepository,
            ApplicationFormRepository applicationFormRepository,
            TdsAssetPublishIntegrationService assetPublishIntegrationService,
            TdsExchangeIntegrationService exchangeIntegrationService,
            WalletSettlementCoordinator walletSettlementCoordinator,
            TdsRequestContextBuilder requestContextBuilder,
            IntegrationRetryTaskRepository integrationRetryTaskRepository,
            IntegrationRetryProperties integrationRetryProperties,
            TdsIntegrationProperties tdsIntegrationProperties,
            ObjectMapper objectMapper) {
        this.portalRepository = portalRepository;
        this.assetRepository = assetRepository;
        this.assetDeliveryConfigMapper = assetDeliveryConfigMapper;
        this.catalogRepository = catalogRepository;
        this.applicationFormRepository = applicationFormRepository;
        this.assetPublishIntegrationService = assetPublishIntegrationService;
        this.exchangeIntegrationService = exchangeIntegrationService;
        this.walletSettlementCoordinator = walletSettlementCoordinator;
        this.requestContextBuilder = requestContextBuilder;
        this.integrationRetryTaskRepository = integrationRetryTaskRepository;
        this.integrationRetryProperties = integrationRetryProperties;
        this.tdsIntegrationProperties = tdsIntegrationProperties;
        this.objectMapper = objectMapper;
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
        var templateBinding = resolvePublishTemplateBinding(order);
        portalRepository.updatePublishTemplateBinding(
                order.getPublishOrderNo(),
                templateBinding.policyTemplateId(),
                templateBinding.policyTemplateCode(),
                templateBinding.contractTemplateId(),
                templateBinding.contractTemplateCode());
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
                        buildPolicyFromTemplate(policyId, assetId, templateBinding.policyTemplateContent()),
                        DEFAULT_CONTEXT),
                List.of(buildContractDefinitionFromTemplate(
                        contractDefinitionId,
                        policyId,
                        assetId,
                        templateBinding.contractTemplateContent())));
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
            assetRepository.savePublishSnapshot(order.getPublishOrderNo(), buildPublishSnapshot(response, templateBinding));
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
                        buildPublishSnapshot(resolvedAssetId, resolvedPolicyId, resolvedContractIds, templateBinding));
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
        var providerParticipantId = resolveProviderParticipantId();
        var transferPushUrl = resolveTransferPushUrl(order);
        var request = new TdsTypedSpaceClient.DataExchangeStartRequest(
                null,
                new TdsTypedSpaceClient.NegotiationRequest(
                        tdsIntegrationProperties.getConnectorAddress(),
                        tdsIntegrationProperties.getProviderDid(),
                        tdsIntegrationProperties.getProviderDid(),
                        providerParticipantId,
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
                        transferPushUrl,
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
            var summary = ("已发起底座交换 negotiationId=%s transferId=%s" + summarizeBusinessLedger(response.businessTransfer())).formatted(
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

    private String summarizeBusinessLedger(TdsTypedSpaceClient.BusinessTransferRecord record) {
        if (record == null) {
            return "";
        }
        return "；底座用量台账 transferStatus=%s rewardStatus=%s settlementStatus=%s".formatted(
                valueOrDash(record.transferStatus()),
                valueOrDash(record.rewardStatus()),
                valueOrDash(record.settlementStatus()));
    }

    private String resolveProviderParticipantId() {
        return firstNonBlank(tdsIntegrationProperties.getProviderParticipantId(), "tds-provider-participant");
    }

    private String resolveTransferPushUrl(DataApplicationOrderEntity order) {
        var publishOrder = portalRepository.findLatestPublishOrderByAssetName(order.getAssetName());
        if (publishOrder != null && StringUtils.hasText(publishOrder.getPublishOrderNo())) {
            var deliveryConfig = assetDeliveryConfigMapper.selectOne(Wrappers.<AssetDeliveryConfigEntity>lambdaQuery()
                    .eq(AssetDeliveryConfigEntity::getPublishOrderNo, publishOrder.getPublishOrderNo())
                    .orderByDesc(AssetDeliveryConfigEntity::getUpdatedAt)
                    .last("limit 1"));
            if (deliveryConfig != null
                    && StringUtils.hasText(deliveryConfig.getCallbackUrl())
                    && !deliveryConfig.getCallbackUrl().contains("example.com")) {
                return deliveryConfig.getCallbackUrl();
            }
        }
        return firstNonBlank(tdsIntegrationProperties.getTransferPushUrl(), "http://receiver:9000/push");
    }

    private TemplateBinding resolvePublishTemplateBinding(AssetPublishOrderEntity order) {
        var policyTemplateCode = firstNonBlank(order.getPolicyTemplateCode(), defaultPolicyTemplateCode(order.getAssetName()));
        var contractTemplateCode = firstNonBlank(order.getContractTemplateCode(), DEFAULT_CONTRACT_TEMPLATE_CODE);
        var policyTemplate = catalogRepository.findEnabledTemplateByCode(policyTemplateCode);
        if (policyTemplate == null && !DEFAULT_POLICY_TEMPLATE_CODE.equals(policyTemplateCode)) {
            policyTemplateCode = DEFAULT_POLICY_TEMPLATE_CODE;
            policyTemplate = catalogRepository.findEnabledTemplateByCode(policyTemplateCode);
        }
        var contractTemplate = catalogRepository.findEnabledTemplateByCode(contractTemplateCode);
        if (contractTemplate == null && !DEFAULT_CONTRACT_TEMPLATE_CODE.equals(contractTemplateCode)) {
            contractTemplateCode = DEFAULT_CONTRACT_TEMPLATE_CODE;
            contractTemplate = catalogRepository.findEnabledTemplateByCode(contractTemplateCode);
        }
        return new TemplateBinding(
                policyTemplate == null ? null : policyTemplate.getTemplateId(),
                policyTemplateCode,
                policyTemplate == null ? null : policyTemplate.getTemplateContent(),
                contractTemplate == null ? null : contractTemplate.getTemplateId(),
                contractTemplateCode,
                contractTemplate == null ? null : contractTemplate.getTemplateContent());
    }

    private String defaultPolicyTemplateCode(String assetName) {
        return catalogRepository.findByAssetName(assetName)
                .filter(asset -> StringUtils.hasText(asset.getSensitivityLevel()) && asset.getSensitivityLevel().contains("L3"))
                .map(asset -> STRICT_POLICY_TEMPLATE_CODE)
                .orElse(DEFAULT_POLICY_TEMPLATE_CODE);
    }

    private TdsTypedSpaceClient.Policy buildPolicyFromTemplate(String policyId, String assetId, String templateContent) {
        var policyType = "odrl:Set";
        var actionType = "use";
        var constraints = new ArrayList<TdsTypedSpaceClient.PolicyConstraint>();
        var policyTarget = assetId;
        try {
            if (StringUtils.hasText(templateContent)) {
                var root = objectMapper.readTree(templateContent);
                policyType = textValue(root, "type", policyType);
                actionType = textValue(root, "permission", actionType);
                policyTarget = textValue(root, "target", policyTarget);
                readConstraints(root.path("constraint"), constraints);
                readConstraints(root.path("constraints"), constraints);
            }
        } catch (Exception exception) {
            // 模板内容异常时保底发布最小策略，错误会进入发布快照便于治理人员修正模板。
        }
        return new TdsTypedSpaceClient.Policy(
                policyId,
                policyType,
                null,
                policyTarget,
                List.of(new TdsTypedSpaceClient.PolicyPermission(
                        new TdsTypedSpaceClient.PolicyAction(actionType),
                        policyTarget,
                        constraints.isEmpty() ? null : constraints)),
                null,
                null);
    }

    private TdsTypedSpaceClient.ContractDefinitionRequest buildContractDefinitionFromTemplate(
            String contractDefinitionId,
            String policyId,
            String assetId,
            String templateContent) {
        var accessPolicyId = policyId;
        var contractPolicyId = policyId;
        try {
            if (StringUtils.hasText(templateContent)) {
                var root = objectMapper.readTree(templateContent);
                accessPolicyId = textValue(root, "accessPolicyId", accessPolicyId);
                contractPolicyId = textValue(root, "contractPolicyId", contractPolicyId);
                if (StringUtils.hasText(root.path("policyRef").asText(null))) {
                    contractPolicyId = policyId;
                }
            }
        } catch (Exception exception) {
            // 合同模板异常时保底使用本次发布生成的策略，避免模板脏数据阻断审批后发布。
        }
        return new TdsTypedSpaceClient.ContractDefinitionRequest(
                contractDefinitionId,
                accessPolicyId,
                contractPolicyId,
                List.of(new TdsTypedSpaceClient.AssetSelectorCriterion(
                        "https://w3id.org/edc/v0.0.1/ns/id",
                        "=",
                        assetId)),
                DEFAULT_CONTEXT);
    }

    private void readConstraints(JsonNode node, List<TdsTypedSpaceClient.PolicyConstraint> constraints) {
        if (node == null || node.isMissingNode() || node.isNull()) {
            return;
        }
        if (node.isArray()) {
            node.forEach(item -> readConstraints(item, constraints));
            return;
        }
        var leftOperand = textValue(node, "leftOperand", null);
        var operator = textValue(node, "operator", null);
        var rightOperand = textValue(node, "rightOperand", null);
        if (StringUtils.hasText(leftOperand) && StringUtils.hasText(operator) && StringUtils.hasText(rightOperand)) {
            constraints.add(new TdsTypedSpaceClient.PolicyConstraint(leftOperand, operator, rightOperand));
        }
    }

    private String textValue(JsonNode node, String fieldName, String defaultValue) {
        if (node == null || !node.hasNonNull(fieldName)) {
            return defaultValue;
        }
        var value = node.path(fieldName).asText();
        return StringUtils.hasText(value) ? value : defaultValue;
    }

    private String buildPublishSnapshot(TdsTypedSpaceClient.PublishDataOfferingResponse response, TemplateBinding templateBinding) {
        return buildPublishSnapshot(
                response.assetId(),
                response.policyId(),
                response.contractDefinitionIds() == null ? null : String.join(",", response.contractDefinitionIds()),
                templateBinding);
    }

    private String buildPublishSnapshot(String assetId, String policyId, String contractDefinitionIds, TemplateBinding templateBinding) {
        return """
                {"assetId":"%s","policyId":"%s","contractDefinitionIds":"%s","policyTemplateCode":"%s","contractTemplateCode":"%s"}
                """.formatted(
                valueOrDash(assetId),
                valueOrDash(policyId),
                valueOrDash(contractDefinitionIds),
                valueOrDash(templateBinding.policyTemplateCode()),
                valueOrDash(templateBinding.contractTemplateCode()));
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

    private record TemplateBinding(
            String policyTemplateId,
            String policyTemplateCode,
            String policyTemplateContent,
            String contractTemplateId,
            String contractTemplateCode,
            String contractTemplateContent) {
    }
}
