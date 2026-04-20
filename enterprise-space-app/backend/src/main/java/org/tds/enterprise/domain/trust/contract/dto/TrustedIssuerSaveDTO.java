package org.tds.enterprise.domain.trust.contract.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

/**
 * 可信签发方保存请求。
 */
@Schema(description = "可信签发方保存请求")
public record TrustedIssuerSaveDTO(
        @Schema(description = "签发方记录编号；为空时系统自动生成")
        String issuerId,
        @NotBlank(message = "签发方 DID 不能为空")
        @Schema(description = "签发方 DID", requiredMode = Schema.RequiredMode.REQUIRED)
        String issuerDid,
        @NotBlank(message = "签发方名称不能为空")
        @Schema(description = "签发方名称", requiredMode = Schema.RequiredMode.REQUIRED)
        String issuerName,
        @Schema(description = "信任状态", example = "TRUSTED")
        String trustStatus,
        @Schema(description = "支持的凭证类型，逗号分隔")
        String supportedCredentialTypes) {
}
