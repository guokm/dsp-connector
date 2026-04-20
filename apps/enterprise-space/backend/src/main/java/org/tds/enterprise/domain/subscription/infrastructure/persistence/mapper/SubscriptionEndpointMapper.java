package org.tds.enterprise.domain.subscription.infrastructure.persistence.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.tds.enterprise.domain.subscription.infrastructure.persistence.entity.SubscriptionEndpointEntity;

/**
 * 订阅端点 Mapper。
 */
@Mapper
public interface SubscriptionEndpointMapper extends BaseMapper<SubscriptionEndpointEntity> {
}
