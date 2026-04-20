package org.tds.enterprise.domain.workflow.infrastructure.persistence.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

/**
 * 审批实例实体。
 */
@Data
@TableName("workflow_instance")
public class WorkflowInstanceEntity {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String instanceId;
    private String tenantId;
    private String businessType;
    private String businessId;
    private String templateCode;
    private String currentStage;
    private String status;
    private String initiator;
    private LocalDateTime startedAt;
    private LocalDateTime finishedAt;
}
