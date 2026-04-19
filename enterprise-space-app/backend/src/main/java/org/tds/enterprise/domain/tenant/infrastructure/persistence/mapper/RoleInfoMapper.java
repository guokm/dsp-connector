package org.tds.enterprise.domain.tenant.infrastructure.persistence.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.tds.enterprise.domain.tenant.infrastructure.persistence.entity.RoleInfoEntity;

/**
 * 角色 Mapper。
 */
@Mapper
public interface RoleInfoMapper extends BaseMapper<RoleInfoEntity> {
}
