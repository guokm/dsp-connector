package org.tds.enterprise.domain.asset.infrastructure.persistence.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.tds.enterprise.domain.asset.infrastructure.persistence.entity.AssetDeliveryConfigEntity;

/**
 * 资产交付配置 Mapper。
 */
@Mapper
public interface AssetDeliveryConfigMapper extends BaseMapper<AssetDeliveryConfigEntity> {
}
