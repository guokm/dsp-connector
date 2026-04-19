package org.tds.enterprise.foundation.integration.log.persistence.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.tds.enterprise.foundation.integration.log.persistence.entity.IntegrationAuditLogEntity;

/**
 * 集成审计日志 Mapper。
 */
@Mapper
public interface IntegrationAuditLogMapper extends BaseMapper<IntegrationAuditLogEntity> {
}
