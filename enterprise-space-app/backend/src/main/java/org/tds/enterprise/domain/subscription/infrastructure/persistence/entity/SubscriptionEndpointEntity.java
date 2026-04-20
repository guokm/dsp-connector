package org.tds.enterprise.domain.subscription.infrastructure.persistence.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

/**
 * 订阅端点实体。
 */
@Data
@TableName("subscription_endpoint")
public class SubscriptionEndpointEntity {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String endpointId;
    private String tenantId;
    private String endpointName;
    private String callbackUrl;
    private String secretKey;
    private String status;
    private String creator;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
