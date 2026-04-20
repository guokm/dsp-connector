package org.tds.enterprise.foundation.integration.retry.persistence.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

/**
 * 集成补偿任务实体。
 */
@Data
@TableName("integration_retry_task")
public class IntegrationRetryTaskEntity {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String retryTaskId;
    private String taskType;
    private String businessType;
    private String businessId;
    private String requestPayload;
    private String outboxEventId;
    private String taskStatus;
    private Integer retryCount;
    private Integer maxRetryCount;
    private LocalDateTime nextRetryAt;
    private String lastErrorMessage;
    private String deadLetterReason;
    private LocalDateTime deadLetterAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
