package org.tds.enterprise.foundation.integration.service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.tds.enterprise.domain.portal.infrastructure.persistence.entity.DataApplicationOrderEntity;
import org.tds.enterprise.domain.portal.infrastructure.persistence.repository.PortalRepository;
import org.tds.enterprise.domain.subscription.infrastructure.persistence.entity.SubscriptionTaskEntity;
import org.tds.enterprise.domain.subscription.infrastructure.persistence.repository.SubscriptionRepository;
import org.tds.enterprise.foundation.integration.config.IntegrationRetryProperties;
import org.tds.enterprise.foundation.integration.context.TdsRequestContextBuilder;
import org.tds.enterprise.foundation.integration.retry.persistence.repository.IntegrationRetryTaskRepository;
import org.tds.enterprise.foundation.integration.wallet.persistence.repository.WalletSettlementRepository;
import org.tds.enterprise.foundation.tenant.TenantContext;
import org.tds.sdk.TdsTypedSpaceClient;

/**
 * 钱包结算编排服务。
 */
@Service
public class WalletSettlementCoordinator {
    private static final String RETRY_TASK_TYPE = "WALLET_SETTLEMENT_RETRY";

    private final TdsWalletIntegrationService walletIntegrationService;
    private final TdsRequestContextBuilder requestContextBuilder;
    private final WalletSettlementRepository walletSettlementRepository;
    private final PortalRepository portalRepository;
    private final SubscriptionRepository subscriptionRepository;
    private final IntegrationRetryTaskRepository integrationRetryTaskRepository;
    private final IntegrationRetryProperties integrationRetryProperties;

    public WalletSettlementCoordinator(
            TdsWalletIntegrationService walletIntegrationService,
            TdsRequestContextBuilder requestContextBuilder,
            WalletSettlementRepository walletSettlementRepository,
            PortalRepository portalRepository,
            SubscriptionRepository subscriptionRepository,
            IntegrationRetryTaskRepository integrationRetryTaskRepository,
            IntegrationRetryProperties integrationRetryProperties) {
        this.walletIntegrationService = walletIntegrationService;
        this.requestContextBuilder = requestContextBuilder;
        this.walletSettlementRepository = walletSettlementRepository;
        this.portalRepository = portalRepository;
        this.subscriptionRepository = subscriptionRepository;
        this.integrationRetryTaskRepository = integrationRetryTaskRepository;
        this.integrationRetryProperties = integrationRetryProperties;
    }

    public IntegrationExecutionResult settleApplicationExchange(
            DataApplicationOrderEntity order,
            TenantContext operatorContext,
            boolean enqueueRetryTask) {
        if (order == null) {
            return new IntegrationExecutionResult(false, "NOT_FOUND", "未找到申请单，无法结算", "未找到申请单");
        }
        return settle(
                "DATA_APPLICATION",
                order.getApplicationOrderNo(),
                order.getOrgId(),
                order.getTenantId(),
                order.getOrgId(),
                order.getTransferId(),
                order.getContractId(),
                order.getAssetId(),
                operatorContext,
                "businessType=DATA_APPLICATION,applicationOrderNo=" + order.getApplicationOrderNo(),
                enqueueRetryTask);
    }

    public IntegrationExecutionResult settleSubscriptionDelivery(
            String deliveryId,
            SubscriptionTaskEntity task,
            boolean enqueueRetryTask) {
        if (task == null) {
            return new IntegrationExecutionResult(false, "NOT_FOUND", "未找到订阅任务，无法结算", "未找到订阅任务");
        }
        var order = portalRepository.findApplicationOrderEntity(task.getApplicationOrderNo());
        if (order == null) {
            return new IntegrationExecutionResult(false, "NOT_FOUND", "未找到订阅关联申请单，无法结算", "未找到订阅关联申请单");
        }
        return settle(
                "SUBSCRIPTION",
                deliveryId,
                order.getOrgId(),
                task.getTenantId(),
                order.getOrgId(),
                order.getTransferId(),
                order.getContractId(),
                order.getAssetId(),
                null,
                "businessType=SUBSCRIPTION,deliveryId=%s,subscriptionTaskId=%s,applicationOrderNo=%s"
                        .formatted(deliveryId, task.getSubscriptionTaskId(), task.getApplicationOrderNo()),
                enqueueRetryTask);
    }

    public IntegrationExecutionResult retryWalletSettlement(String businessType, String businessId, String requestPayload) {
        if ("DATA_APPLICATION".equalsIgnoreCase(businessType)) {
            var applicationOrderNo = extractPayloadValue(requestPayload, "applicationOrderNo", businessId);
            return settleApplicationExchange(portalRepository.findApplicationOrderEntity(applicationOrderNo), null, false);
        }
        if ("SUBSCRIPTION".equalsIgnoreCase(businessType)) {
            var subscriptionTaskId = extractPayloadValue(requestPayload, "subscriptionTaskId", null);
            var deliveryId = extractPayloadValue(requestPayload, "deliveryId", businessId);
            return settleSubscriptionDelivery(deliveryId, subscriptionRepository.findTaskEntity(subscriptionTaskId), false);
        }
        return new IntegrationExecutionResult(false, "UNSUPPORTED", "未支持的钱包结算补偿类型", "businessType=" + businessType);
    }

    private IntegrationExecutionResult settle(
            String businessType,
            String businessId,
            String partnerOrgId,
            String tenantId,
            String orgId,
            String transferId,
            String contractId,
            String assetId,
            TenantContext operatorContext,
            String retryPayload,
            boolean enqueueRetryTask) {
        if (!StringUtils.hasText(transferId) || !StringUtils.hasText(contractId) || !StringUtils.hasText(assetId)) {
            var message = "底座交换标识不完整，等待交换完成后再结算";
            saveFailure(businessType, businessId, partnerOrgId, message);
            if (enqueueRetryTask) {
                enqueueRetry(businessType, businessId, retryPayload, message);
            }
            return new IntegrationExecutionResult(false, "RETRY_PENDING", message, message);
        }
        var context = operatorContext == null ? buildSystemContext(tenantId, orgId) : operatorContext;
        var request = new TdsTypedSpaceClient.WalletSettlementTriggerRequest(
                transferId,
                contractId,
                assetId,
                "reward-" + normalizeBusinessId(businessId),
                1L,
                null,
                "LOCAL_RECORDED");
        try {
            var response = walletIntegrationService.triggerSettlement(
                    requestContextBuilder.build(context),
                    businessId,
                    request);
            if (response == null || !Boolean.TRUE.equals(response.recorded())) {
                var message = firstNonBlank(
                        response == null ? null : response.message(),
                        response == null ? null : response.status(),
                        "wallet-service 未记录结算，已进入补偿队列");
                saveFailure(businessType, businessId, partnerOrgId, message);
                if (enqueueRetryTask) {
                    enqueueRetry(businessType, businessId, retryPayload, message);
                }
                return new IntegrationExecutionResult(false, "RETRY_PENDING", message, message);
            }
            var settlementStatus = firstNonBlank(response.status(), "RECORDED");
            var settlementId = response == null ? null : response.settlementId();
            var rewardStatus = "RECORDED".equalsIgnoreCase(settlementStatus) || "LOCAL_RECORDED".equalsIgnoreCase(settlementStatus)
                    ? "RECORDED"
                    : request.rewardStatus();
            walletSettlementRepository.saveOrUpdate(
                    businessType,
                    businessId,
                    partnerOrgId,
                    response == null ? null : response.walletUserId(),
                    settlementId,
                    settlementStatus,
                    rewardStatus,
                    response == null ? null : response.settlementAmount(),
                    "POINT",
                    null);
            writeBackBusinessSettlement(businessType, businessId, retryPayload, settlementId, rewardStatus);
            return new IntegrationExecutionResult(true, "SUCCESS", "钱包结算已触发", null);
        } catch (RuntimeException exception) {
            var errorMessage = trimMessage(exception.getMessage());
            saveFailure(businessType, businessId, partnerOrgId, errorMessage);
            if (enqueueRetryTask) {
                enqueueRetry(businessType, businessId, retryPayload, errorMessage);
            }
            return new IntegrationExecutionResult(false, "RETRY_PENDING", "钱包结算失败，已进入补偿队列", errorMessage);
        }
    }

    private void writeBackBusinessSettlement(
            String businessType,
            String businessId,
            String retryPayload,
            String settlementId,
            String rewardStatus) {
        if ("DATA_APPLICATION".equalsIgnoreCase(businessType)) {
            portalRepository.updateApplicationSettlementResult(businessId, settlementId, rewardStatus);
            return;
        }
        if ("SUBSCRIPTION".equalsIgnoreCase(businessType)) {
            var subscriptionTaskId = extractPayloadValue(retryPayload, "subscriptionTaskId", null);
            subscriptionRepository.updateTaskSettlementResult(subscriptionTaskId, settlementId, rewardStatus);
        }
    }

    private void saveFailure(String businessType, String businessId, String partnerOrgId, String errorMessage) {
        walletSettlementRepository.saveOrUpdate(
                businessType,
                businessId,
                partnerOrgId,
                null,
                null,
                "FAILED",
                "FAILED",
                null,
                "POINT",
                trimMessage(errorMessage));
    }

    private void enqueueRetry(String businessType, String businessId, String requestPayload, String errorMessage) {
        integrationRetryTaskRepository.saveOrUpdatePending(
                RETRY_TASK_TYPE,
                businessType,
                businessId,
                requestPayload,
                errorMessage,
                integrationRetryProperties.getMaxRetryCount(),
                LocalDateTime.now().plusSeconds(integrationRetryProperties.getRetryDelaySeconds()));
    }

    private TenantContext buildSystemContext(String tenantId, String orgId) {
        return new TenantContext(
                "wallet-settlement-" + UUID.randomUUID(),
                firstNonBlank(tenantId, "tenant-platform"),
                firstNonBlank(orgId, "org-platform"),
                "system",
                List.of("ROLE_PLATFORM_ADMIN"),
                "SYSTEM",
                "system",
                "系统钱包结算",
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

    private String normalizeBusinessId(String businessId) {
        if (!StringUtils.hasText(businessId)) {
            return UUID.randomUUID().toString().substring(0, 8);
        }
        return businessId.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "-");
    }

    private String trimMessage(String message) {
        if (!StringUtils.hasText(message)) {
            return "钱包结算失败，底座未返回明确错误";
        }
        return message.length() > 480 ? message.substring(0, 480) : message;
    }

    private String firstNonBlank(String... values) {
        if (values == null) {
            return "";
        }
        for (var value : values) {
            if (StringUtils.hasText(value)) {
                return value;
            }
        }
        return "";
    }
}
