package org.tds.enterprise.domain.subscription.infrastructure.persistence.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.tds.enterprise.domain.subscription.infrastructure.persistence.entity.SubscriptionCallbackLogEntity;

/**
 * 订阅回调日志 Mapper。
 */
@Mapper
public interface SubscriptionCallbackLogMapper extends BaseMapper<SubscriptionCallbackLogEntity> {
}
