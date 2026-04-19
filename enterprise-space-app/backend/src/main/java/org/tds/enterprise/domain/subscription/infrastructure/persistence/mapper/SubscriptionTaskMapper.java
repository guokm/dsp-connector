package org.tds.enterprise.domain.subscription.infrastructure.persistence.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.tds.enterprise.domain.subscription.infrastructure.persistence.entity.SubscriptionTaskEntity;

/**
 * 订阅任务 Mapper。
 */
@Mapper
public interface SubscriptionTaskMapper extends BaseMapper<SubscriptionTaskEntity> {
}
