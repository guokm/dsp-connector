package org.tds.enterprise.domain.catalog.contract.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

/**
 * 策略或合同模板保存请求。
 */
@Schema(description = "策略或合同模板保存请求")
public record CatalogTemplateSaveDTO(
        @Schema(description = "模板编号；为空时系统自动生成")
        String templateId,
        @Schema(description = "模板类型：POLICY=策略模板，CONTRACT=合同模板", example = "POLICY")
        @NotBlank
        String templateType,
        @Schema(description = "模板编码", example = "POLICY_STANDARD_INTERNAL")
        @NotBlank
        String templateCode,
        @Schema(description = "模板名称", example = "内部授权标准策略")
        @NotBlank
        String templateName,
        @Schema(description = "模板说明")
        String description,
        @Schema(description = "模板内容，建议存放 ODRL / 合同定义 JSON 摘要")
        @NotBlank
        String templateContent) {
}
