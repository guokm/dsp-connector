package org.tds.market.domain.order.infrastructure.persistence.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;

@TableName("market_retry_task")
public class MarketRetryTaskEntity {
    @TableId
    public String retryTaskId;
    public String eventId;
    public String commandKey;
    public String taskType;
    public String retryStatus;
    public Integer retryCount;
    public String errorMessage;
    public LocalDateTime createdAt;
    public LocalDateTime nextRetryAt;
}
