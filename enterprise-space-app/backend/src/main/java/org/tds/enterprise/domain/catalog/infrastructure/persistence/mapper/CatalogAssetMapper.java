package org.tds.enterprise.domain.catalog.infrastructure.persistence.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.tds.enterprise.domain.catalog.infrastructure.persistence.entity.CatalogAssetEntity;

/**
 * 目录资产缓存 Mapper。
 */
@Mapper
public interface CatalogAssetMapper extends BaseMapper<CatalogAssetEntity> {
}
