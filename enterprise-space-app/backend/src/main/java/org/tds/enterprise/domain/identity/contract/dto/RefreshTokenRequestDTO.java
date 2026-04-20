package org.tds.enterprise.domain.identity.contract.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

/**
 * 刷新令牌请求对象。
 */
@Schema(description = "刷新令牌请求参数")
public record RefreshTokenRequestDTO(
        @Schema(description = "刷新令牌", example = "esr-1234567890abcdef")
        @NotBlank(message = "不能为空")
        String refreshToken) {
}
