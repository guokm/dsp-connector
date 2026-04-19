package org.tds.enterprise.app.web.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.tds.enterprise.domain.tenant.application.TenantManagementService;
import org.tds.enterprise.domain.tenant.contract.dto.RoleSaveDTO;
import org.tds.enterprise.foundation.api.ApiResponse;
import org.tds.enterprise.foundation.contract.dto.PageQueryDTO;

/**
 * 角色管理接口。
 */
@RestController
@RequestMapping("/api/enterprise-space/role")
@Tag(name = "角色管理", description = "角色和权限管理接口")
public class RoleController {
    private final TenantManagementService tenantManagementService;

    public RoleController(TenantManagementService tenantManagementService) {
        this.tenantManagementService = tenantManagementService;
    }

    @PostMapping("/list")
    @Operation(summary = "分页查询角色")
    public ApiResponse<?> list(@RequestBody(required = false) PageQueryDTO queryDTO) {
        return ApiResponse.success(tenantManagementService.listRoles(queryDTO));
    }

    @PostMapping("/save")
    @Operation(summary = "新增角色")
    public ApiResponse<?> save(@Valid @RequestBody RoleSaveDTO command) {
        return ApiResponse.success(tenantManagementService.saveRole(command));
    }

    @PutMapping("/update")
    @Operation(summary = "更新角色")
    public ApiResponse<?> update(@Valid @RequestBody RoleSaveDTO command) {
        return ApiResponse.success(tenantManagementService.updateRole(command));
    }

    @DeleteMapping("/delete")
    @Operation(summary = "删除角色")
    public ApiResponse<Void> delete(@RequestParam String roleId) {
        tenantManagementService.deleteRole(roleId);
        return ApiResponse.success(null);
    }
}
