package org.tds.enterprise.domain.identity.contract.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

/**
 * 外部身份源真实回调请求对象。
 */
@Schema(description = "外部身份源真实回调请求参数")
public record IdentitySourceCallbackDTO(
        @Schema(description = "OAuth2/OIDC state，系统内使用登录票据号", example = "ticket-12345678")
        @NotBlank(message = "不能为空")
        String state,
        @Schema(description = "OAuth2/OIDC 授权码", example = "splxlOBeZQQYbYS6WxSbIA")
        String code,
        @Schema(description = "身份源错误码")
        String error,
        @Schema(description = "身份源错误描述")
        String errorDescription) {
}
