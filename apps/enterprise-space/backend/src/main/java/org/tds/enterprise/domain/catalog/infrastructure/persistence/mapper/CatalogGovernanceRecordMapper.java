package org.tds.enterprise.domain.catalog.infrastructure.persistence.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.tds.enterprise.domain.catalog.infrastructure.persistence.entity.CatalogGovernanceRecordEntity;

/**
 * 目录治理记录 Mapper。
 */
@Mapper
public interface CatalogGovernanceRecordMapper extends BaseMapper<CatalogGovernanceRecordEntity> {
}
