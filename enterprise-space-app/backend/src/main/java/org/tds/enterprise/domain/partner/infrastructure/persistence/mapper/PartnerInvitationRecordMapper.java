package org.tds.enterprise.domain.partner.infrastructure.persistence.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.tds.enterprise.domain.partner.infrastructure.persistence.entity.PartnerInvitationRecordEntity;

/**
 * 伙伴邀请记录 Mapper。
 */
@Mapper
public interface PartnerInvitationRecordMapper extends BaseMapper<PartnerInvitationRecordEntity> {
}
