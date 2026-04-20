package org.tds.enterprise.domain.identity.contract.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;

/**
 * 外部身份源授权响应对象。
 */
@Schema(description = "外部身份源授权响应")
public record IdentitySourceAuthorizeVO(
        @Schema(description = "登录票据号")
        String ticketNo,
        @Schema(description = "租户编号")
        String tenantId,
        @Schema(description = "身份源编码")
        String idpCode,
        @Schema(description = "身份源类型")
        String idpType,
        @Schema(description = "登录模式")
        String loginMode,
        @Schema(description = "身份源展示名称")
        String displayName,
        @Schema(description = "前端模拟回调页地址")
        String callbackPath,
        @Schema(description = "演示用外部账号编码")
        String mockExternalUserCode,
        @Schema(description = "演示用外部展示名称")
        String mockDisplayName,
        @Schema(description = "真实身份源授权地址，存在时前端应直接跳转")
        String authorizationUrl,
        @Schema(description = "票据过期时间")
        LocalDateTime expireAt) {
}
