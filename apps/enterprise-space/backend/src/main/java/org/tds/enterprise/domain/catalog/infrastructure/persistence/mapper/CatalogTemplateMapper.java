package org.tds.enterprise.domain.catalog.infrastructure.persistence.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.tds.enterprise.domain.catalog.infrastructure.persistence.entity.CatalogTemplateEntity;

/**
 * 策略 / 合同模板 Mapper。
 */
@Mapper
public interface CatalogTemplateMapper extends BaseMapper<CatalogTemplateEntity> {
}
