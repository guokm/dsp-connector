package org.tds.enterprise.domain.catalog.contract.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

/**
 * 目录资产治理动作请求。
 */
@Schema(description = "目录资产治理动作请求")
public record CatalogGovernanceActionDTO(
        @Schema(description = "资产编号", example = "asset-risk-001")
        @NotBlank
        String assetId,
        @Schema(description = "治理原因")
        String reason) {
}
