package org.tds.enterprise.domain.audit.infrastructure.persistence.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.tds.enterprise.domain.audit.infrastructure.persistence.entity.NotificationRecordEntity;

/**
 * 通知记录 Mapper。
 */
@Mapper
public interface NotificationRecordMapper extends BaseMapper<NotificationRecordEntity> {
}
