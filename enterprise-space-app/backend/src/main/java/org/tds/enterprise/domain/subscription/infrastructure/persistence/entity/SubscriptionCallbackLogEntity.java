package org.tds.enterprise.domain.subscription.infrastructure.persistence.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

/**
 * 订阅回调日志实体。
 */
@Data
@TableName("subscription_callback_log")
public class SubscriptionCallbackLogEntity {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String callbackLogId;
    private String tenantId;
    private String subscriptionTaskId;
    private String endpointId;
    private String callbackUrl;
    private String callbackStatus;
    private Integer retryCount;
    private String responseSummary;
    private String eventId;
    private String idempotencyKey;
    private String signatureAlgorithm;
    private String signatureValue;
    private String requestHeadersSummary;
    private LocalDateTime createdAt;
    private LocalDateTime lastRetryAt;
    private LocalDateTime nextRetryAt;
    private LocalDateTime updatedAt;
}
