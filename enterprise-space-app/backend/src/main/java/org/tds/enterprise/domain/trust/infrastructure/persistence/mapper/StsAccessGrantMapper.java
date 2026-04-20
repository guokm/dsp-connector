package org.tds.enterprise.domain.trust.infrastructure.persistence.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.tds.enterprise.domain.trust.infrastructure.persistence.entity.StsAccessGrantEntity;

/**
 * STS 访问授权 Mapper。
 */
@Mapper
public interface StsAccessGrantMapper extends BaseMapper<StsAccessGrantEntity> {
}
