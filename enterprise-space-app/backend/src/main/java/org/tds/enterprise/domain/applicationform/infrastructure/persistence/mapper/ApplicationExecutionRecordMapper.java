package org.tds.enterprise.domain.applicationform.infrastructure.persistence.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.tds.enterprise.domain.applicationform.infrastructure.persistence.entity.ApplicationExecutionRecordEntity;

/**
 * 申请执行记录 Mapper。
 */
@Mapper
public interface ApplicationExecutionRecordMapper extends BaseMapper<ApplicationExecutionRecordEntity> {
}
