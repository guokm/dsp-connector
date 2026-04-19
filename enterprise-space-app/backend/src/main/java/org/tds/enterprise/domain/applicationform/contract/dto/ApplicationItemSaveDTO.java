package org.tds.enterprise.domain.applicationform.contract.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

/**
 * 申请项保存参数。
 */
@Schema(description = "申请项保存参数")
public record ApplicationItemSaveDTO(
        String itemId,
        @NotBlank(message = "申请单号不能为空")
        String applicationOrderNo,
        @NotBlank(message = "资产名称不能为空")
        String assetName,
        @NotBlank(message = "使用用途不能为空")
        String purpose,
        @NotBlank(message = "使用时效不能为空")
        String useDuration,
        @NotBlank(message = "目标系统不能为空")
        String targetSystem) {
}
