package org.tds.enterprise.domain.subscription.application;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.LocalDateTime;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.tds.enterprise.domain.subscription.contract.vo.SubscriptionCallbackLogVO;
import org.tds.enterprise.domain.subscription.infrastructure.persistence.repository.SubscriptionRepository;
import org.tds.enterprise.foundation.integration.config.CallbackProperties;
import org.tds.enterprise.foundation.integration.service.WalletSettlementCoordinator;

/**
 * 订阅回调分发器。
 */
@Component
public class SubscriptionCallbackDispatcher {
    private static final Logger log = LoggerFactory.getLogger(SubscriptionCallbackDispatcher.class);

    private final SubscriptionRepository subscriptionRepository;
    private final CallbackProperties callbackProperties;
    private final WalletSettlementCoordinator walletSettlementCoordinator;
    private final HttpClient httpClient;

    public SubscriptionCallbackDispatcher(
            SubscriptionRepository subscriptionRepository,
            CallbackProperties callbackProperties,
            WalletSettlementCoordinator walletSettlementCoordinator) {
        this.subscriptionRepository = subscriptionRepository;
        this.callbackProperties = callbackProperties;
        this.walletSettlementCoordinator = walletSettlementCoordinator;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(callbackProperties.getConnectTimeoutSeconds()))
                .build();
    }

    public SubscriptionCallbackLogVO executeNow(String subscriptionTaskId) {
        var task = subscriptionRepository.findTaskEntity(subscriptionTaskId);
        if (task == null) {
            throw new org.tds.enterprise.foundation.exception.BusinessException("未找到订阅任务");
        }
        var endpoint = subscriptionRepository.findEndpointEntity(task.getEndpointId());
        if (endpoint == null) {
            throw new org.tds.enterprise.foundation.exception.BusinessException("未找到订阅回调端点");
        }
        subscriptionRepository.touchTaskExecution(subscriptionTaskId);
        var deliveryResult = dispatch(endpoint.getCallbackUrl(), endpoint.getSecretKey(), buildPayload(task.getApplicationOrderNo(), task.getAssetName(), task.getSubscriptionTaskId()));
        var deliveryRecord = subscriptionRepository.saveDeliveryRecord(
                task.getSubscriptionTaskId(),
                task.getTenantId(),
                task.getEndpointId(),
                deliveryResult.success() ? "SUCCESS" : "FAILED",
                deliveryResult.summary());
        if (deliveryResult.success()) {
            walletSettlementCoordinator.settleSubscriptionDelivery(deliveryRecord.getDeliveryId(), task, true);
        }
        return subscriptionRepository.saveCallbackLog(
                task.getSubscriptionTaskId(),
                task.getTenantId(),
                task.getEndpointId(),
                endpoint.getCallbackUrl(),
                deliveryResult.success() ? "SUCCESS" : "FAILED",
                0,
                deliveryResult.summary(),
                deliveryResult.success() ? null : LocalDateTime.now().plusSeconds(callbackProperties.getRetryDelaySeconds()));
    }

    public SubscriptionCallbackLogVO retryCallback(String callbackLogId) {
        var callbackLog = subscriptionRepository.findCallbackLogEntity(callbackLogId);
        if (callbackLog == null) {
            throw new org.tds.enterprise.foundation.exception.BusinessException("未找到待重试的回调日志");
        }
        var endpoint = subscriptionRepository.findEndpointEntity(callbackLog.getEndpointId());
        if (endpoint == null) {
            throw new org.tds.enterprise.foundation.exception.BusinessException("未找到回调端点配置");
        }
        var task = subscriptionRepository.findTaskEntity(callbackLog.getSubscriptionTaskId());
        var payload = buildPayload(
                task == null ? "-" : task.getApplicationOrderNo(),
                task == null ? "-" : task.getAssetName(),
                callbackLog.getSubscriptionTaskId());
        var deliveryResult = dispatch(endpoint.getCallbackUrl(), endpoint.getSecretKey(), payload);
        return subscriptionRepository.updateCallbackLogResult(
                callbackLogId,
                deliveryResult.success() ? "SUCCESS" : "FAILED",
                deliveryResult.summary(),
                deliveryResult.success() ? null : LocalDateTime.now().plusSeconds(callbackProperties.getRetryDelaySeconds()),
                true);
    }

    /**
     * 自动重试只处理失败且到了重试时间的记录，避免无上限打爆下游系统。
     */
    @Scheduled(fixedDelayString = "${enterprise.callback.retry-delay-seconds:300}000", initialDelay = 45000)
    public void retryFailedCallbacks() {
        var dueLogs = subscriptionRepository.listDueCallbackLogs(10, callbackProperties.getMaxRetryCount());
        for (var dueLog : dueLogs) {
            try {
                retryCallback(dueLog.getCallbackLogId());
            } catch (RuntimeException exception) {
                log.warn("subscription callback retry failed callbackLogId={} error={}", dueLog.getCallbackLogId(), exception.getMessage());
            }
        }
    }

    private CallbackDispatchResult dispatch(String callbackUrl, String secretKey, String payload) {
        if (!StringUtils.hasText(callbackUrl)) {
            return new CallbackDispatchResult(false, "回调地址为空");
        }
        if (shouldSimulate(callbackUrl)) {
            return new CallbackDispatchResult(true, "SIMULATED HTTP 200");
        }
        try {
            var requestBuilder = HttpRequest.newBuilder()
                    .uri(URI.create(callbackUrl))
                    .timeout(Duration.ofSeconds(callbackProperties.getConnectTimeoutSeconds()))
                    .header("Content-Type", "application/json");
            if (StringUtils.hasText(secretKey)) {
                requestBuilder.header("X-Callback-Secret", secretKey);
            }
            var response = httpClient.send(
                    requestBuilder.POST(HttpRequest.BodyPublishers.ofString(payload)).build(),
                    HttpResponse.BodyHandlers.ofString());
            var summary = "HTTP %s".formatted(response.statusCode());
            return new CallbackDispatchResult(response.statusCode() >= 200 && response.statusCode() < 300, summary);
        } catch (Exception exception) {
            return new CallbackDispatchResult(false, shorten(exception.getMessage()));
        }
    }

    private boolean shouldSimulate(String callbackUrl) {
        return callbackProperties.isSimulateExampleEndpoint() && callbackUrl.contains("example.com");
    }

    private String buildPayload(String applicationOrderNo, String assetName, String subscriptionTaskId) {
        return """
                {"applicationOrderNo":"%s","assetName":"%s","subscriptionTaskId":"%s","deliveredAt":"%s"}
                """.formatted(applicationOrderNo, assetName, subscriptionTaskId, LocalDateTime.now());
    }

    private String shorten(String message) {
        if (!StringUtils.hasText(message)) {
            return "回调发送失败";
        }
        return message.length() > 200 ? message.substring(0, 200) : message;
    }

    private record CallbackDispatchResult(boolean success, String summary) {
    }
}
