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
import org.tds.enterprise.domain.tenant.contract.dto.DepartmentSaveDTO;
import org.tds.enterprise.foundation.api.ApiResponse;
import org.tds.enterprise.foundation.contract.dto.PageQueryDTO;

/**
 * 部门管理接口。
 */
@RestController
@RequestMapping("/api/enterprise-space/department")
@Tag(name = "部门管理", description = "部门主档管理接口")
public class DepartmentController {
    private final TenantManagementService tenantManagementService;

    public DepartmentController(TenantManagementService tenantManagementService) {
        this.tenantManagementService = tenantManagementService;
    }

    @PostMapping("/list")
    @Operation(summary = "分页查询部门")
    public ApiResponse<?> list(@RequestBody(required = false) PageQueryDTO queryDTO) {
        return ApiResponse.success(tenantManagementService.listDepartments(queryDTO));
    }

    @PostMapping("/save")
    @Operation(summary = "新增部门")
    public ApiResponse<?> save(@Valid @RequestBody DepartmentSaveDTO command) {
        return ApiResponse.success(tenantManagementService.saveDepartment(command));
    }

    @PutMapping("/update")
    @Operation(summary = "更新部门")
    public ApiResponse<?> update(@Valid @RequestBody DepartmentSaveDTO command) {
        return ApiResponse.success(tenantManagementService.updateDepartment(command));
    }

    @DeleteMapping("/delete")
    @Operation(summary = "删除部门")
    public ApiResponse<Void> delete(@RequestParam String departmentId) {
        tenantManagementService.deleteDepartment(departmentId);
        return ApiResponse.success(null);
    }
}
