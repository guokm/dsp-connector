package org.tds.enterprise.domain.portal.contract.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

/**
 * 新建资产发布单参数。
 */
@Schema(description = "新建资产发布单参数")
public record CreateAssetPublishOrderDTO(
        @Schema(description = "资产名称", example = "联合风控命中画像")
        @NotBlank(message = "资产名称不能为空")
        String assetName) {
}
