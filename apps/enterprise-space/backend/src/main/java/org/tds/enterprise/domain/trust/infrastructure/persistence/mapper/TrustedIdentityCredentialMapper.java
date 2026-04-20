package org.tds.enterprise.domain.trust.infrastructure.persistence.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.tds.enterprise.domain.trust.infrastructure.persistence.entity.TrustedIdentityCredentialEntity;

/**
 * 可信身份凭证 Mapper。
 */
@Mapper
public interface TrustedIdentityCredentialMapper extends BaseMapper<TrustedIdentityCredentialEntity> {
}
