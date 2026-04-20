package org.tds.enterprise.domain.applicationform.infrastructure.persistence.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.tds.enterprise.domain.applicationform.infrastructure.persistence.entity.ApplicationAttachmentEntity;

/**
 * 申请附件 Mapper。
 */
@Mapper
public interface ApplicationAttachmentMapper extends BaseMapper<ApplicationAttachmentEntity> {
}
