package org.tds.enterprise.domain.identity.contract.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

/**
 * 登录请求对象。
 */
@Schema(description = "登录请求参数")
public record LoginDTO(
        @Schema(description = "租户编码", example = "tenant-platform")
        @NotBlank(message = "不能为空")
        String tenantCode,
        @Schema(description = "登录账号", example = "admin")
        @NotBlank(message = "不能为空")
        String username,
        @Schema(description = "登录密码", example = "123456")
        @NotBlank(message = "不能为空")
        String password,
        @Schema(description = "用户类型", example = "INTERNAL")
        @NotBlank(message = "不能为空")
        String userType,
        @Schema(description = "身份源编码，走 LDAP 或本地身份源时可显式传入", example = "idp-local-platform")
        String idpCode,
        @Schema(description = "MFA 挑战编号，开启强制 MFA 时需要", example = "mfa-12345678")
        String mfaChallengeId,
        @Schema(description = "MFA 动态验证码，开启强制 MFA 时需要", example = "123456")
        String mfaCode) {
}
