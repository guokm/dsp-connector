package org.tds.enterprise.domain.tenant.infrastructure.persistence.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.tds.enterprise.domain.tenant.infrastructure.persistence.entity.TenantDepartmentEntity;

/**
 * 部门 Mapper。
 */
@Mapper
public interface TenantDepartmentMapper extends BaseMapper<TenantDepartmentEntity> {
}
