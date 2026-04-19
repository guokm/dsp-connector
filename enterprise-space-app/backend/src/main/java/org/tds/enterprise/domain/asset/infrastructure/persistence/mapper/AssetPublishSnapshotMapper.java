package org.tds.enterprise.domain.asset.infrastructure.persistence.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.tds.enterprise.domain.asset.infrastructure.persistence.entity.AssetPublishSnapshotEntity;

/**
 * 资产发布快照 Mapper。
 */
@Mapper
public interface AssetPublishSnapshotMapper extends BaseMapper<AssetPublishSnapshotEntity> {
}
