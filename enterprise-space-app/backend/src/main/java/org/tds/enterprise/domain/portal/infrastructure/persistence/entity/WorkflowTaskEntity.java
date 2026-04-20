package org.tds.enterprise.domain.portal.infrastructure.persistence.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

/**
 * 审批待办实体。
 */
@Data
@TableName("workflow_task")
public class WorkflowTaskEntity {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String taskId;
    private String tenantId;
    private String orderNo;
    private String assetName;
    private String stage;
    private String assignee;
    private String priority;
    private LocalDateTime createdAt;
}
