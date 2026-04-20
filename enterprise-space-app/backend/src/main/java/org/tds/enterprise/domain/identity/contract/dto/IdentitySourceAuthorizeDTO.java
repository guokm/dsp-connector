package org.tds.enterprise.domain.identity.contract.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

/**
 * 外部身份源授权请求对象。
 */
@Schema(description = "外部身份源授权请求参数")
public record IdentitySourceAuthorizeDTO(
        @Schema(description = "租户编码或租户编号", example = "tenant-platform")
        @NotBlank(message = "不能为空")
        String tenantCode,
        @Schema(description = "身份源编码", example = "idp-oidc-platform")
        @NotBlank(message = "不能为空")
        String idpCode,
        @Schema(description = "用户类型", example = "INTERNAL")
        @NotBlank(message = "不能为空")
        String userType,
        @Schema(description = "登录完成后的回跳地址", example = "/home")
        String redirectUri) {
}
