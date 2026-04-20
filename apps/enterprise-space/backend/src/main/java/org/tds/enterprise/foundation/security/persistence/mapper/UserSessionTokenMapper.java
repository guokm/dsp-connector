package org.tds.enterprise.foundation.security.persistence.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.tds.enterprise.foundation.security.persistence.entity.UserSessionTokenEntity;

/**
 * 用户会话 Mapper。
 */
@Mapper
public interface UserSessionTokenMapper extends BaseMapper<UserSessionTokenEntity> {
}
