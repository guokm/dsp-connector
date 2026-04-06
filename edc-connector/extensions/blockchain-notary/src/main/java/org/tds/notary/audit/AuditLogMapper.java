package org.tds.notary.audit;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;

/**
 * AuditLogMapper
 * 采用 MyBatis Plus 提供开箱即用的 DB 持久化操作
 */
@Mapper
public interface AuditLogMapper extends BaseMapper<AuditLog> {
    // 除了 BaseMapper 的 insert(), selectById(), 可在此追加复合 SQL
}
