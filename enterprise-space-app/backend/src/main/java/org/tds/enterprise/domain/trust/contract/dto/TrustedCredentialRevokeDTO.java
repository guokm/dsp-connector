package org.tds.enterprise.domain.trust.contract.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

/**
 * 可信身份凭证撤销请求。
 */
@Schema(description = "可信身份凭证撤销请求")
public record TrustedCredentialRevokeDTO(
        @NotBlank(message = "凭证编号不能为空")
        @Schema(description = "凭证编号", requiredMode = Schema.RequiredMode.REQUIRED)
        String credentialId,
        @NotBlank(message = "撤销原因不能为空")
        @Schema(description = "撤销原因", requiredMode = Schema.RequiredMode.REQUIRED)
        String reason) {
}
