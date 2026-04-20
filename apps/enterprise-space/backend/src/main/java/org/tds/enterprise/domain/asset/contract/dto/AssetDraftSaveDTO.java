package org.tds.enterprise.domain.asset.contract.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

/**
 * 资产草稿保存参数。
 */
@Schema(description = "资产草稿保存参数")
public record AssetDraftSaveDTO(
        String draftId,
        @NotBlank(message = "租户编号不能为空")
        String tenantId,
        @NotBlank(message = "资产名称不能为空")
        String assetName,
        @NotBlank(message = "主题域不能为空")
        String themeDomain,
        @NotBlank(message = "资产描述不能为空")
        String description,
        @NotBlank(message = "交付方式不能为空")
        String deliveryMode,
        @NotBlank(message = "责任人不能为空")
        String ownerName) {
}
