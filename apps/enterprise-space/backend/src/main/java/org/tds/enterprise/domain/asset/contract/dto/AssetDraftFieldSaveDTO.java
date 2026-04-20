package org.tds.enterprise.domain.asset.contract.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

/**
 * 资产草稿字段保存参数。
 */
@Schema(description = "资产草稿字段保存参数")
public record AssetDraftFieldSaveDTO(
        String fieldId,
        @NotBlank(message = "草稿编号不能为空")
        String draftId,
        @NotBlank(message = "字段名称不能为空")
        String fieldName,
        @NotBlank(message = "字段类型不能为空")
        String fieldType,
        @NotBlank(message = "字段分级不能为空")
        String classificationLevel,
        boolean nullableFlag,
        String description,
        Integer sortOrder) {
}
