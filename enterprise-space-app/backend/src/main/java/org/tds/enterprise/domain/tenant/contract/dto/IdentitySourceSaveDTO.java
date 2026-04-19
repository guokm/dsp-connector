package org.tds.enterprise.domain.tenant.contract.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

/**
 * 身份源保存参数。
 */
@Schema(description = "身份源保存参数")
public record IdentitySourceSaveDTO(
        String idpCode,
        @NotBlank(message = "租户编号不能为空")
        String tenantId,
        @NotBlank(message = "展示名称不能为空")
        String displayName,
        @NotBlank(message = "身份源类型不能为空")
        String idpType,
        @NotBlank(message = "登录方式不能为空")
        String loginMode,
        Boolean enabledFlag,
        String configurationSummary) {
}
