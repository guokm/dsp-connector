package org.tds.enterprise.domain.portal.infrastructure.persistence.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.tds.enterprise.domain.portal.infrastructure.persistence.entity.WorkflowTaskEntity;

/**
 * 审批待办 Mapper。
 */
@Mapper
public interface WorkflowTaskMapper extends BaseMapper<WorkflowTaskEntity> {
}
