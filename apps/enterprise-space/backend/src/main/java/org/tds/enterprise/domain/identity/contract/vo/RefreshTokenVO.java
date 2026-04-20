package org.tds.enterprise.domain.identity.contract.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

/**
 * 刷新会话返回对象。
 */
@Schema(description = "刷新会话响应")
public record RefreshTokenVO(
        @Schema(description = "新的访问令牌")
        String accessToken,
        @Schema(description = "新的刷新令牌")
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
        @Schema(description = "本次刷新保留的身份源编码")
        String idpCode,
        @Schema(description = "刷新成功后的默认跳转路径")
        String redirectPath) {
}
