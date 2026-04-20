package org.tds.enterprise.domain.subscription.infrastructure.persistence.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

/**
 * 订阅交付记录实体。
 */
@Data
@TableName("subscription_delivery_record")
public class SubscriptionDeliveryRecordEntity {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String deliveryId;
    private String tenantId;
    private String subscriptionTaskId;
    private String endpointId;
    private String deliveryStatus;
    private String payloadSummary;
    private LocalDateTime deliveredAt;
}
