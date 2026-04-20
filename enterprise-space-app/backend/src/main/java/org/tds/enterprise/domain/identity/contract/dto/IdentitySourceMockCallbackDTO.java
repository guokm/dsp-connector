package org.tds.enterprise.domain.identity.contract.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

/**
 * 外部身份源模拟回调请求对象。
 */
@Schema(description = "外部身份源模拟回调请求参数")
public record IdentitySourceMockCallbackDTO(
        @Schema(description = "登录票据号", example = "ticket-12345678")
        @NotBlank(message = "不能为空")
        String ticketNo,
        @Schema(description = "外部用户编码，当前演示阶段会映射到系统账号", example = "admin")
        String externalUserCode,
        @Schema(description = "外部返回展示名", example = "平台 OIDC 管理员")
        String displayName) {
}
