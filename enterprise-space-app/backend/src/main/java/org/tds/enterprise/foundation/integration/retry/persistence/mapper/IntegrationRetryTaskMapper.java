package org.tds.enterprise.foundation.integration.retry.persistence.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.tds.enterprise.foundation.integration.retry.persistence.entity.IntegrationRetryTaskEntity;

/**
 * 集成补偿任务 Mapper。
 */
@Mapper
public interface IntegrationRetryTaskMapper extends BaseMapper<IntegrationRetryTaskEntity> {
}
