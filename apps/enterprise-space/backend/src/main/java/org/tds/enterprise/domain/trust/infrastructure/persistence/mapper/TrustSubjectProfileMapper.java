package org.tds.enterprise.domain.trust.infrastructure.persistence.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.tds.enterprise.domain.trust.infrastructure.persistence.entity.TrustSubjectProfileEntity;

/**
 * 可信主体聚合快照 Mapper。
 */
@Mapper
public interface TrustSubjectProfileMapper extends BaseMapper<TrustSubjectProfileEntity> {
}
