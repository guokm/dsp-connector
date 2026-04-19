package org.tds.enterprise.domain.tenant.infrastructure.persistence.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.tds.enterprise.domain.tenant.infrastructure.persistence.entity.TenantApplicationBindingEntity;

/**
 * 租户应用绑定 Mapper。
 */
@Mapper
public interface TenantApplicationBindingMapper extends BaseMapper<TenantApplicationBindingEntity> {
}
