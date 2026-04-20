package org.tds.enterprise.domain.subscription.infrastructure.persistence.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

/**
 * 订阅任务实体。
 */
@Data
@TableName("subscription_task")
public class SubscriptionTaskEntity {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String subscriptionTaskId;
    private String tenantId;
    private String applicationOrderNo;
    private String assetName;
    private String endpointId;
    private String scheduleExpression;
    private String status;
    private String creator;
    private String settlementId;
    private String rewardStatus;
    private LocalDateTime lastExecutionAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
