package org.tds.enterprise.domain.workflow.infrastructure.persistence.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.tds.enterprise.domain.workflow.infrastructure.persistence.entity.WorkflowTemplateEntity;

/**
 * 审批模板 Mapper。
 */
@Mapper
public interface WorkflowTemplateMapper extends BaseMapper<WorkflowTemplateEntity> {
}
