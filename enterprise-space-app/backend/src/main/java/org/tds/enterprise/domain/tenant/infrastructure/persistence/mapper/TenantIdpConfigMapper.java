package org.tds.enterprise.domain.tenant.infrastructure.persistence.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.tds.enterprise.domain.tenant.infrastructure.persistence.entity.TenantIdpConfigEntity;

/**
 * 身份源配置 Mapper。
 */
@Mapper
public interface TenantIdpConfigMapper extends BaseMapper<TenantIdpConfigEntity> {
}
