package org.tds.enterprise.domain.partner.infrastructure.persistence.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.tds.enterprise.domain.partner.infrastructure.persistence.entity.PartnerUserAccountEntity;

/**
 * 伙伴用户账号 Mapper。
 */
@Mapper
public interface PartnerUserAccountMapper extends BaseMapper<PartnerUserAccountEntity> {
}
