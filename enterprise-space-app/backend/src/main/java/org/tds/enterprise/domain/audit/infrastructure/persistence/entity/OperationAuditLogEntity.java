package org.tds.enterprise.domain.audit.infrastructure.persistence.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

/**
 * 操作审计实体。
 */
@Data
@TableName("operation_audit_log")
public class OperationAuditLogEntity {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String operationId;
    private String businessType;
    private String businessId;
    private String operationName;
    private String operatorName;
    private String resultStatus;
    private String detailSummary;
    private LocalDateTime createdAt;
}
