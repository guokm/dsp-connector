package org.tds.enterprise.domain.workflow.infrastructure.persistence.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

/**
 * 审批动作记录实体。
 */
@Data
@TableName("workflow_action_record")
public class WorkflowActionRecordEntity {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String actionId;
    private String instanceId;
    private String taskId;
    private String actionType;
    private String operatorName;
    private String actionComment;
    private String targetAssignee;
    private LocalDateTime createdAt;
}
