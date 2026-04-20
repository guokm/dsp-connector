package org.tds.enterprise.domain.asset.infrastructure.persistence.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.tds.enterprise.domain.asset.infrastructure.persistence.entity.CatalogSyncRecordEntity;

/**
 * 目录同步记录 Mapper。
 */
@Mapper
public interface CatalogSyncRecordMapper extends BaseMapper<CatalogSyncRecordEntity> {
}
