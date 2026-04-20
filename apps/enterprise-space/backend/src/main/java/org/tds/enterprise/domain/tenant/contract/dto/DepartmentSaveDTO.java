package org.tds.enterprise.domain.tenant.contract.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

/**
 * 部门保存参数。
 */
@Schema(description = "部门保存参数")
public record DepartmentSaveDTO(
        String departmentId,
        @NotBlank(message = "租户编号不能为空")
        String tenantId,
        @NotBlank(message = "组织编号不能为空")
        String orgId,
        @NotBlank(message = "部门名称不能为空")
        String departmentName,
        String parentId,
        String leaderName) {
}
