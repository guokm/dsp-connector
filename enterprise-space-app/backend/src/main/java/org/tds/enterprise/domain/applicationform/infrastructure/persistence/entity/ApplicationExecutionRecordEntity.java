package org.tds.enterprise.domain.applicationform.infrastructure.persistence.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

/**
 * 申请执行记录实体。
 */
@Data
@TableName("application_execution_record")
public class ApplicationExecutionRecordEntity {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String executionId;
    private String applicationOrderNo;
    private String executionType;
    private String status;
    private String receiptSummary;
    private String errorMessage;
    private LocalDateTime lastSyncAt;
    private LocalDateTime updatedAt;
}
