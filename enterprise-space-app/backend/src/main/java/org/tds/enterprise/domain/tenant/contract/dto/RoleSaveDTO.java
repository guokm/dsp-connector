package org.tds.enterprise.domain.tenant.contract.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import java.util.List;

/**
 * 角色保存参数。
 */
@Schema(description = "角色保存参数")
public record RoleSaveDTO(
        String roleId,
        @NotBlank(message = "租户编号不能为空")
        String tenantId,
        @NotBlank(message = "角色编码不能为空")
        String roleCode,
        @NotBlank(message = "角色名称不能为空")
        String roleName,
        @NotBlank(message = "数据权限范围不能为空")
        String dataScope,
        List<String> permissionCodes) {
}
