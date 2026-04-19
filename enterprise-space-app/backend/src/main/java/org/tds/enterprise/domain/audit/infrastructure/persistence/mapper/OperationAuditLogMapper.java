package org.tds.enterprise.domain.audit.infrastructure.persistence.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.tds.enterprise.domain.audit.infrastructure.persistence.entity.OperationAuditLogEntity;

/**
 * 操作审计 Mapper。
 */
@Mapper
public interface OperationAuditLogMapper extends BaseMapper<OperationAuditLogEntity> {
}
