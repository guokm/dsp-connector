package org.tds.enterprise.domain.catalog.contract.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

/**
 * 数据执行治理规则请求。
 */
@Schema(description = "数据执行治理规则请求")
public record CatalogExecutionGovernanceDTO(
        @NotBlank(message = "资产编号不能为空")
        String assetId,
        @Schema(description = "脱敏策略", example = "MASK_PHONE")
        String maskingStrategy,
        @Schema(description = "是否启用水印")
        Boolean watermarkEnabled,
        @Schema(description = "血缘摘要")
        String lineageSummary,
        @Schema(description = "质量规则摘要")
        String qualityRuleSummary,
        @Schema(description = "治理原因")
        String reason) {
}
