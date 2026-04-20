package org.tds.enterprise.domain.trust.contract.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

/**
 * STS 访问票据签发请求。
 */
@Schema(description = "STS 访问票据签发请求")
public record StsTokenIssueDTO(
        @NotBlank(message = "伙伴机构编号不能为空")
        @Schema(description = "伙伴机构编号", requiredMode = Schema.RequiredMode.REQUIRED)
        String partnerOrgId,
        @Schema(description = "凭证编号；为空时使用该机构最新有效凭证")
        String credentialId,
        @NotBlank(message = "访问对象不能为空")
        @Schema(description = "访问对象", example = "tds-catalog-api", requiredMode = Schema.RequiredMode.REQUIRED)
        String audience,
        @Schema(description = "访问范围", example = "catalog:read application:create")
        String scope,
        @Schema(description = "有效期分钟数；为空默认 60 分钟")
        Integer ttlMinutes) {
}
