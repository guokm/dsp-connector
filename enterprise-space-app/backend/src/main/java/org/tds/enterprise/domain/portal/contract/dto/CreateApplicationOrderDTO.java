package org.tds.enterprise.domain.portal.contract.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

/**
 * 新建数据申请单参数。
 */
@Schema(description = "新建数据申请单参数")
public record CreateApplicationOrderDTO(
        @Schema(description = "资产名称", example = "客户经营评分标签")
        @NotBlank(message = "资产名称不能为空")
        String assetName) {
}
