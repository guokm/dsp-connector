package org.tds.enterprise.domain.workflow.infrastructure.persistence.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.tds.enterprise.domain.workflow.infrastructure.persistence.entity.WorkflowActionRecordEntity;

/**
 * 审批动作记录 Mapper。
 */
@Mapper
public interface WorkflowActionRecordMapper extends BaseMapper<WorkflowActionRecordEntity> {
}
