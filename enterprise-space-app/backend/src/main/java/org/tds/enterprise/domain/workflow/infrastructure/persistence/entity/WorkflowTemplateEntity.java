package org.tds.enterprise.domain.workflow.infrastructure.persistence.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * 审批模板实体。
 */
@Data
@TableName("workflow_template")
public class WorkflowTemplateEntity {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String templateCode;
    private String businessType;
    private String templateName;
    private String nodeDefinition;
    private String status;
}
