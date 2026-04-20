package org.tds.enterprise.domain.identity.contract.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

/**
 * 登录响应对象。
 */
@Schema(description = "登录成功响应")
public record LoginVO(
        @Schema(description = "访问令牌")
        String accessToken,
        @Schema(description = "刷新令牌")
        String refreshToken,
        @Schema(description = "用户编号")
        String userId,
        @Schema(description = "展示名称")
        String displayName,
        @Schema(description = "租户编号")
        String tenantId,
        @Schema(description = "组织编号")
        String orgId,
        @Schema(description = "用户类型")
        String userType,
        @Schema(description = "角色编码集合")
        List<String> roleCodes,
        @Schema(description = "本次登录采用的身份源编码")
        String idpCode,
        @Schema(description = "登录后的默认跳转路径")
        String redirectPath) {
}
