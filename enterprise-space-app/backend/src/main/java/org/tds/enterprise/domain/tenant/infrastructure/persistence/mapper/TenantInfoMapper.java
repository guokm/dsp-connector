package org.tds.enterprise.domain.tenant.infrastructure.persistence.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.tds.enterprise.domain.tenant.infrastructure.persistence.entity.TenantInfoEntity;

/**
 * 租户信息 Mapper。
 */
@Mapper
public interface TenantInfoMapper extends BaseMapper<TenantInfoEntity> {
}
