package org.tds.enterprise.domain.catalog.infrastructure.persistence.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.tds.enterprise.domain.catalog.infrastructure.persistence.entity.CatalogPolicyEntity;

/**
 * 目录策略缓存 Mapper。
 */
@Mapper
public interface CatalogPolicyMapper extends BaseMapper<CatalogPolicyEntity> {
}
