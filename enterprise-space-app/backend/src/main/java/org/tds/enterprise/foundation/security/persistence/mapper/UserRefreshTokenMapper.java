package org.tds.enterprise.foundation.security.persistence.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.tds.enterprise.foundation.security.persistence.entity.UserRefreshTokenEntity;

/**
 * 刷新令牌 Mapper。
 */
@Mapper
public interface UserRefreshTokenMapper extends BaseMapper<UserRefreshTokenEntity> {
}
