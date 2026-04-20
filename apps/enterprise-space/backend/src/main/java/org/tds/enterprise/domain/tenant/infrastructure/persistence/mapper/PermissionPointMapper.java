package org.tds.enterprise.domain.tenant.infrastructure.persistence.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.tds.enterprise.domain.tenant.infrastructure.persistence.entity.PermissionPointEntity;

/**
 * 权限点 Mapper。
 */
@Mapper
public interface PermissionPointMapper extends BaseMapper<PermissionPointEntity> {
}
