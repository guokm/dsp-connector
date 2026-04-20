package org.tds.enterprise.foundation.integration.retry;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.tds.enterprise.foundation.integration.config.IntegrationRetryProperties;
import org.tds.enterprise.foundation.integration.retry.persistence.repository.IntegrationRetryTaskRepository;
import org.tds.enterprise.foundation.integration.service.BusinessIntegrationOrchestrator;
import org.tds.enterprise.foundation.integration.service.CatalogSyncCoordinator;
import org.tds.enterprise.foundation.integration.service.IntegrationExecutionResult;
import org.tds.enterprise.foundation.integration.service.WalletSettlementCoordinator;
import org.tds.enterprise.foundation.integration.retry.persistence.entity.IntegrationRetryTaskEntity;

/**
 * 集成补偿调度器。
 */
@Component
public class IntegrationRetryScheduler {
    private static final Logger log = LoggerFactory.getLogger(IntegrationRetryScheduler.class);

    private final IntegrationRetryTaskRepository integrationRetryTaskRepository;
    private final BusinessIntegrationOrchestrator businessIntegrationOrchestrator;
    private final CatalogSyncCoordinator catalogSyncCoordinator;
    private final WalletSettlementCoordinator walletSettlementCoordinator;
    private final IntegrationRetryProperties integrationRetryProperties;

    public IntegrationRetryScheduler(
            IntegrationRetryTaskRepository integrationRetryTaskRepository,
            BusinessIntegrationOrchestrator businessIntegrationOrchestrator,
            CatalogSyncCoordinator catalogSyncCoordinator,
            WalletSettlementCoordinator walletSettlementCoordinator,
            IntegrationRetryProperties integrationRetryProperties) {
        this.integrationRetryTaskRepository = integrationRetryTaskRepository;
        this.businessIntegrationOrchestrator = businessIntegrationOrchestrator;
        this.catalogSyncCoordinator = catalogSyncCoordinator;
        this.walletSettlementCoordinator = walletSettlementCoordinator;
        this.integrationRetryProperties = integrationRetryProperties;
    }

    /**
     * 当前按固定频率扫描补偿任务；后续如果接入 MQ，可平滑替换为事件驱动。
     */
    @Scheduled(fixedDelayString = "${enterprise.integration.retry.retry-delay-seconds:120}000", initialDelay = 30000)
    public void processDueTasks() {
        if (!integrationRetryProperties.isEnabled()) {
            return;
        }
        var tasks = integrationRetryTaskRepository.listDueTasks(integrationRetryProperties.getBatchSize());
        for (var task : tasks) {
            processTask(task);
        }
    }

    public IntegrationExecutionResult processNow(String retryTaskId) {
        var task = integrationRetryTaskRepository.findByRetryTaskId(retryTaskId);
        if (task == null) {
            return new IntegrationExecutionResult(false, "NOT_FOUND", "未找到补偿任务", "未找到补偿任务");
        }
        return processTask(task);
    }

    private IntegrationExecutionResult processTask(IntegrationRetryTaskEntity task) {
        integrationRetryTaskRepository.markProcessing(task.getId());
        try {
            var result = executeTask(task.getTaskType(), task.getBusinessType(), task.getBusinessId(), task.getRequestPayload());
            if (result.success()) {
                integrationRetryTaskRepository.markSuccess(task.getId());
            } else {
                integrationRetryTaskRepository.markFailure(
                        task.getId(),
                        result.errorMessage(),
                        integrationRetryProperties.getRetryDelaySeconds());
            }
            return result;
        } catch (RuntimeException exception) {
            log.warn("integration retry failed taskType={} businessId={} error={}", task.getTaskType(), task.getBusinessId(), exception.getMessage());
            integrationRetryTaskRepository.markFailure(
                    task.getId(),
                    exception.getMessage(),
                    integrationRetryProperties.getRetryDelaySeconds());
            return new IntegrationExecutionResult(false, "FAILED", "补偿执行失败", exception.getMessage());
        }
    }

    private IntegrationExecutionResult executeTask(String taskType, String businessType, String businessId, String requestPayload) {
        return switch (taskType) {
            case "ASSET_PUBLISH_RETRY" -> businessIntegrationOrchestrator.retryPublishOrder(businessId);
            case "EXCHANGE_START_RETRY" -> businessIntegrationOrchestrator.retryStartExchange(businessId);
            case "CATALOG_SYNC_RETRY" -> catalogSyncCoordinator.retryCatalogSync(requestPayload);
            case "WALLET_SETTLEMENT_RETRY" -> walletSettlementCoordinator.retryWalletSettlement(businessType, businessId, requestPayload);
            default -> new IntegrationExecutionResult(false, "UNSUPPORTED", "未支持的补偿任务类型", "未支持的补偿任务类型: " + taskType);
        };
    }
}
