package org.tds.enterprise.domain.identity.infrastructure.persistence.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.tds.enterprise.domain.identity.infrastructure.persistence.entity.LoginTicketEntity;

/**
 * 登录票据 Mapper。
 */
@Mapper
public interface LoginTicketMapper extends BaseMapper<LoginTicketEntity> {
}
