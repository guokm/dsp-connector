package org.tds.enterprise.domain.workflow.infrastructure.persistence.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.tds.enterprise.domain.workflow.infrastructure.persistence.entity.WorkflowInstanceEntity;

/**
 * 审批实例 Mapper。
 */
@Mapper
public interface WorkflowInstanceMapper extends BaseMapper<WorkflowInstanceEntity> {
}
