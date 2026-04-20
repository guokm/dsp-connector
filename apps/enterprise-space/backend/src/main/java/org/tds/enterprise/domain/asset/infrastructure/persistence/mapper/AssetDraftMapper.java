package org.tds.enterprise.domain.asset.infrastructure.persistence.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.tds.enterprise.domain.asset.infrastructure.persistence.entity.AssetDraftEntity;

/**
 * 资产草稿 Mapper。
 */
@Mapper
public interface AssetDraftMapper extends BaseMapper<AssetDraftEntity> {
}
