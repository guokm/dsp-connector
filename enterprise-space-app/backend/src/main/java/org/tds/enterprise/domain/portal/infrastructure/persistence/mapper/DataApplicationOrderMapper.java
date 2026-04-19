package org.tds.enterprise.domain.portal.infrastructure.persistence.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.tds.enterprise.domain.portal.infrastructure.persistence.entity.DataApplicationOrderEntity;

/**
 * 数据申请单 Mapper。
 */
@Mapper
public interface DataApplicationOrderMapper extends BaseMapper<DataApplicationOrderEntity> {
}
