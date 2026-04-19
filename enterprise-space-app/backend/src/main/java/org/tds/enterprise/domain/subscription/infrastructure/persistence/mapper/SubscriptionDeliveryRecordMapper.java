package org.tds.enterprise.domain.subscription.infrastructure.persistence.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.tds.enterprise.domain.subscription.infrastructure.persistence.entity.SubscriptionDeliveryRecordEntity;

/**
 * 订阅交付记录 Mapper。
 */
@Mapper
public interface SubscriptionDeliveryRecordMapper extends BaseMapper<SubscriptionDeliveryRecordEntity> {
}
