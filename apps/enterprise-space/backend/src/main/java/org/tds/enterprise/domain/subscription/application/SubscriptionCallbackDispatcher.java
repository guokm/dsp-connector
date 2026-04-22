package org.tds.enterprise.domain.subscription.application;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.tds.enterprise.domain.portal.infrastructure.persistence.entity.DataApplicationOrderEntity;
import org.tds.enterprise.domain.portal.infrastructure.persistence.repository.PortalRepository;
import org.tds.enterprise.domain.subscription.contract.vo.SubscriptionCallbackLogVO;
import org.tds.enterprise.domain.subscription.infrastructure.persistence.entity.SubscriptionTaskEntity;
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
    private final PortalRepository portalRepository;
    private final CallbackProperties callbackProperties;
    private final WalletSettlementCoordinator walletSettlementCoordinator;
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;

    public SubscriptionCallbackDispatcher(
            SubscriptionRepository subscriptionRepository,
            PortalRepository portalRepository,
            CallbackProperties callbackProperties,
            WalletSettlementCoordinator walletSettlementCoordinator,
            ObjectMapper objectMapper) {
        this.subscriptionRepository = subscriptionRepository;
        this.portalRepository = portalRepository;
        this.callbackProperties = callbackProperties;
        this.walletSettlementCoordinator = walletSettlementCoordinator;
        this.objectMapper = objectMapper;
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
        var deliveryResult = dispatch(
                endpoint.getCallbackUrl(),
                endpoint.getSecretKey(),
                buildPayload(task),
                null,
                null);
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
                deliveryResult.eventId(),
                deliveryResult.idempotencyKey(),
                deliveryResult.signatureAlgorithm(),
                deliveryResult.signatureValue(),
                deliveryResult.requestHeadersSummary(),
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
        var payload = task == null ? buildFallbackPayload(callbackLog.getSubscriptionTaskId()) : buildPayload(task);
        var deliveryResult = dispatch(
                endpoint.getCallbackUrl(),
                endpoint.getSecretKey(),
                payload,
                callbackLog.getEventId(),
                callbackLog.getIdempotencyKey());
        return subscriptionRepository.updateCallbackLogResult(
                callbackLogId,
                deliveryResult.success() ? "SUCCESS" : "FAILED",
                deliveryResult.summary(),
                deliveryResult.eventId(),
                deliveryResult.idempotencyKey(),
                deliveryResult.signatureAlgorithm(),
                deliveryResult.signatureValue(),
                deliveryResult.requestHeadersSummary(),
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

    private CallbackDispatchResult dispatch(
            String callbackUrl,
            String secretKey,
            String payload,
            String existingEventId,
            String existingIdempotencyKey) {
        var trace = buildTrace(secretKey, payload, existingEventId, existingIdempotencyKey);
        if (!StringUtils.hasText(callbackUrl)) {
            return result(false, "回调地址为空", trace);
        }
        if (shouldSimulate(callbackUrl)) {
            return result(true, summarize("SIMULATED HTTP 200", trace), trace);
        }
        try {
            var requestBuilder = HttpRequest.newBuilder()
                    .uri(URI.create(callbackUrl))
                    .timeout(Duration.ofSeconds(callbackProperties.getConnectTimeoutSeconds()))
                    .header("Content-Type", "application/json")
                    .header("X-TDS-Callback-Event-Id", trace.eventId())
                    .header("X-TDS-Callback-Timestamp", trace.timestamp())
                    .header("X-TDS-Callback-Idempotency-Key", trace.idempotencyKey())
                    .header("X-TDS-Callback-Signature-Algorithm", trace.signatureAlgorithm())
                    .header("X-TDS-Callback-Signature", trace.signatureValue())
                    .header("X-TDS-Source", "enterprise-space-app");
            var response = httpClient.send(
                    requestBuilder.POST(HttpRequest.BodyPublishers.ofString(payload)).build(),
                    HttpResponse.BodyHandlers.ofString());
            var summary = summarize("HTTP %s".formatted(response.statusCode()), trace);
            return result(response.statusCode() >= 200 && response.statusCode() < 300, summary, trace);
        } catch (Exception exception) {
            return result(false, summarize(shorten(exception.getMessage()), trace), trace);
        }
    }

    private boolean shouldSimulate(String callbackUrl) {
        return callbackProperties.isSimulateExampleEndpoint() && callbackUrl.contains("example.com");
    }

    private String buildPayload(SubscriptionTaskEntity task) {
        var order = portalRepository.findApplicationOrderEntity(task.getApplicationOrderNo());
        var deliveredAt = LocalDateTime.now().toString();
        var payload = new LinkedHashMap<String, Object>();
        payload.put("eventType", "TDS_SUBSCRIPTION_DELIVERY");
        payload.put("payloadVersion", "2026-04-22");
        payload.put("subscriptionTaskId", task.getSubscriptionTaskId());
        payload.put("applicationOrderNo", task.getApplicationOrderNo());
        payload.put("assetName", firstNonBlank(task.getAssetName(), order == null ? null : order.getAssetName()));
        payload.put("deliveredAt", deliveredAt);
        payload.put("delivery", Map.of(
                "mode", "PUSH_CALLBACK",
                "status", "DELIVERED",
                "scheduleExpression", firstNonBlank(task.getScheduleExpression())));
        payload.put("dataAccess", buildDataAccess(order, task, deliveredAt));
        payload.put("records", List.of(buildDataRecord(order, task)));
        return writeJson(payload);
    }

    private String buildFallbackPayload(String subscriptionTaskId) {
        var payload = new LinkedHashMap<String, Object>();
        payload.put("eventType", "TDS_SUBSCRIPTION_DELIVERY");
        payload.put("payloadVersion", "2026-04-22");
        payload.put("subscriptionTaskId", subscriptionTaskId);
        payload.put("deliveredAt", LocalDateTime.now().toString());
        payload.put("delivery", Map.of("mode", "PUSH_CALLBACK", "status", "DELIVERED"));
        return writeJson(payload);
    }

    private Map<String, Object> buildDataAccess(
            DataApplicationOrderEntity order,
            SubscriptionTaskEntity task,
            String deliveredAt) {
        var access = new LinkedHashMap<String, Object>();
        access.put("mode", "EDC_TRANSFER_REFERENCE");
        access.put("assetId", firstNonBlank(order == null ? null : order.getAssetId()));
        access.put("transferId", firstNonBlank(order == null ? null : order.getTransferId()));
        access.put("contractId", firstNonBlank(order == null ? null : order.getContractId()));
        access.put("negotiationId", firstNonBlank(order == null ? null : order.getNegotiationId()));
        access.put("trustedCredentialId", firstNonBlank(order == null ? null : order.getTrustedCredentialId()));
        access.put("stsGrantId", firstNonBlank(order == null ? null : order.getStsGrantId()));
        access.put("dataScope", firstNonBlank(order == null ? null : order.getDataScope(), task.getAssetName()));
        access.put("useStartDate", order == null || order.getUseStartDate() == null ? "" : order.getUseStartDate().toString());
        access.put("useEndDate", order == null || order.getUseEndDate() == null ? "" : order.getUseEndDate().toString());
        access.put("deliveredAt", deliveredAt);
        return access;
    }

    private Map<String, Object> buildDataRecord(DataApplicationOrderEntity order, SubscriptionTaskEntity task) {
        var record = new LinkedHashMap<String, Object>();
        record.put("assetId", firstNonBlank(order == null ? null : order.getAssetId()));
        record.put("assetName", firstNonBlank(task.getAssetName(), order == null ? null : order.getAssetName()));
        record.put("applicationOrderNo", firstNonBlank(task.getApplicationOrderNo()));
        record.put("dataScope", firstNonBlank(order == null ? null : order.getDataScope(), task.getAssetName()));
        record.put("transferId", firstNonBlank(order == null ? null : order.getTransferId()));
        record.put("contractId", firstNonBlank(order == null ? null : order.getContractId()));
        return record;
    }

    private String writeJson(Map<String, Object> payload) {
        try {
            return objectMapper.writeValueAsString(payload);
        } catch (Exception exception) {
            throw new org.tds.enterprise.foundation.exception.BusinessException("订阅回调载荷生成失败");
        }
    }

    private CallbackTrace buildTrace(String secretKey, String payload, String existingEventId, String existingIdempotencyKey) {
        var eventId = StringUtils.hasText(existingEventId) ? existingEventId : "event-" + UUID.randomUUID().toString().substring(0, 8);
        var idempotencyKey = StringUtils.hasText(existingIdempotencyKey) ? existingIdempotencyKey : "sub-callback-" + sha256Hex(payload).substring(0, 24);
        var timestamp = String.valueOf(Instant.now().toEpochMilli());
        var algorithm = StringUtils.hasText(secretKey) ? "HMAC-SHA256" : "NONE";
        var signature = StringUtils.hasText(secretKey)
                ? hmacSha256(secretKey, "%s\n%s\n%s\n%s".formatted(eventId, timestamp, idempotencyKey, payload))
                : "";
        return new CallbackTrace(
                eventId,
                timestamp,
                idempotencyKey,
                algorithm,
                signature,
                headersSummary(eventId, timestamp, idempotencyKey, algorithm, signature));
    }

    private String hmacSha256(String secretKey, String signingContent) {
        try {
            var mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secretKey.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            return HexFormat.of().formatHex(mac.doFinal(signingContent.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception exception) {
            throw new org.tds.enterprise.foundation.exception.BusinessException("回调签名生成失败");
        }
    }

    private String sha256Hex(String content) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(content.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception exception) {
            throw new org.tds.enterprise.foundation.exception.BusinessException("回调幂等键生成失败");
        }
    }

    private String headersSummary(String eventId, String timestamp, String idempotencyKey, String algorithm, String signature) {
        // 摘要只保留可排障字段和签名前缀，避免在列表页暴露过长的完整请求头。
        var maskedSignature = StringUtils.hasText(signature) ? signature.substring(0, Math.min(signature.length(), 16)) + "..." : "-";
        return "eventId=%s; timestamp=%s; idempotencyKey=%s; algorithm=%s; signature=%s"
                .formatted(eventId, timestamp, idempotencyKey, algorithm, maskedSignature);
    }

    private String summarize(String status, CallbackTrace trace) {
        return shorten("%s; eventId=%s; idempotencyKey=%s".formatted(status, trace.eventId(), trace.idempotencyKey()));
    }

    private CallbackDispatchResult result(boolean success, String summary, CallbackTrace trace) {
        return new CallbackDispatchResult(
                success,
                summary,
                trace.eventId(),
                trace.idempotencyKey(),
                trace.signatureAlgorithm(),
                trace.signatureValue(),
                trace.requestHeadersSummary());
    }

    private String shorten(String message) {
        if (!StringUtils.hasText(message)) {
            return "回调发送失败";
        }
        return message.length() > 200 ? message.substring(0, 200) : message;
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

    private record CallbackDispatchResult(
            boolean success,
            String summary,
            String eventId,
            String idempotencyKey,
            String signatureAlgorithm,
            String signatureValue,
            String requestHeadersSummary) {
    }

    private record CallbackTrace(
            String eventId,
            String timestamp,
            String idempotencyKey,
            String signatureAlgorithm,
            String signatureValue,
            String requestHeadersSummary) {
    }
}
