package org.tds.enterprise.domain.applicationform.infrastructure.persistence.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.tds.enterprise.domain.applicationform.infrastructure.persistence.entity.DataApplicationItemEntity;

/**
 * 数据申请项 Mapper。
 */
@Mapper
public interface DataApplicationItemMapper extends BaseMapper<DataApplicationItemEntity> {
}
