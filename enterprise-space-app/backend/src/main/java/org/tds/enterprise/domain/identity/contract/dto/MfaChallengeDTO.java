package org.tds.enterprise.domain.identity.contract.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

/**
 * MFA 挑战创建请求。
 */
@Schema(description = "MFA 挑战创建请求")
public record MfaChallengeDTO(
        @NotBlank(message = "租户编码不能为空")
        String tenantCode,
        @NotBlank(message = "登录账号不能为空")
        String username,
        @NotBlank(message = "用户类型不能为空")
        String userType) {
}
