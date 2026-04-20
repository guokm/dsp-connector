package org.tds.enterprise.domain.identity.infrastructure.persistence.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.tds.enterprise.domain.identity.infrastructure.persistence.entity.EmployeeUserEntity;

/**
 * 企业用户 Mapper。
 */
@Mapper
public interface EmployeeUserMapper extends BaseMapper<EmployeeUserEntity> {
}
