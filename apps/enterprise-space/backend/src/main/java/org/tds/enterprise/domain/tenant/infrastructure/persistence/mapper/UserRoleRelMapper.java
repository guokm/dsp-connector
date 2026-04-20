package org.tds.enterprise.domain.tenant.infrastructure.persistence.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.tds.enterprise.domain.tenant.infrastructure.persistence.entity.UserRoleRelEntity;

/**
 * 用户角色关系 Mapper。
 */
@Mapper
public interface UserRoleRelMapper extends BaseMapper<UserRoleRelEntity> {
}
