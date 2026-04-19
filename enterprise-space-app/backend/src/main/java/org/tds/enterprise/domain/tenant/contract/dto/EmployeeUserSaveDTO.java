package org.tds.enterprise.domain.tenant.contract.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import java.util.List;

/**
 * 员工用户保存参数。
 */
@Schema(description = "员工用户保存参数")
public record EmployeeUserSaveDTO(
        String userId,
        @NotBlank(message = "租户编号不能为空")
        String tenantId,
        @NotBlank(message = "租户名称不能为空")
        String tenantName,
        @NotBlank(message = "组织编号不能为空")
        String orgId,
        @NotBlank(message = "组织名称不能为空")
        String orgName,
        @NotBlank(message = "登录账号不能为空")
        String username,
        @NotBlank(message = "登录密码不能为空")
        String password,
        @NotBlank(message = "展示名称不能为空")
        String displayName,
        @NotBlank(message = "岗位不能为空")
        String title,
        List<String> roleCodes) {
}
