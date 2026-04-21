package org.tds.enterprise.domain.portal.contract.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

/**
 * 新建资产发布单参数。
 */
@Schema(description = "新建资产发布单参数")
public record CreateAssetPublishOrderDTO(
        @Schema(description = "资产草稿编号", example = "draft-001")
        @NotBlank(message = "草稿编号不能为空")
        String draftId,
        @Schema(description = "资产名称", example = "联合风控命中画像")
        String assetName,
        @Schema(description = "策略模板编码；为空时按资产敏感级别自动选择")
        String policyTemplateCode,
        @Schema(description = "合同模板编码；为空时使用一次性交换合同模板")
        String contractTemplateCode) {
}
