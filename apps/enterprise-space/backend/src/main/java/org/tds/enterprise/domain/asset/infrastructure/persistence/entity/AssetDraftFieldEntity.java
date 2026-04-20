package org.tds.enterprise.domain.asset.infrastructure.persistence.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * 资产草稿字段实体。
 */
@Data
@TableName("asset_draft_field")
public class AssetDraftFieldEntity {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String fieldId;
    private String draftId;
    private String fieldName;
    private String fieldType;
    private String classificationLevel;
    private Boolean nullableFlag;
    private String description;
    private Integer sortOrder;
}
