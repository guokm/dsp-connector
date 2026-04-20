package org.tds.enterprise.domain.trust.infrastructure.persistence.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.tds.enterprise.domain.trust.infrastructure.persistence.entity.TrustedIssuerEntity;

/**
 * 可信签发方 Mapper。
 */
@Mapper
public interface TrustedIssuerMapper extends BaseMapper<TrustedIssuerEntity> {
}
