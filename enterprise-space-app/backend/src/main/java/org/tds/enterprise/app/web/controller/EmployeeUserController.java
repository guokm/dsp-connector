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
import org.tds.enterprise.domain.tenant.contract.dto.EmployeeUserSaveDTO;
import org.tds.enterprise.foundation.api.ApiResponse;
import org.tds.enterprise.foundation.contract.dto.PageQueryDTO;

/**
 * 员工用户管理接口。
 */
@RestController
@RequestMapping("/api/enterprise-space/employee-user")
@Tag(name = "员工用户管理", description = "员工主档管理接口")
public class EmployeeUserController {
    private final TenantManagementService tenantManagementService;

    public EmployeeUserController(TenantManagementService tenantManagementService) {
        this.tenantManagementService = tenantManagementService;
    }

    @PostMapping("/list")
    @Operation(summary = "分页查询员工")
    public ApiResponse<?> list(@RequestBody(required = false) PageQueryDTO queryDTO) {
        return ApiResponse.success(tenantManagementService.listEmployees(queryDTO));
    }

    @PostMapping("/save")
    @Operation(summary = "新增员工")
    public ApiResponse<?> save(@Valid @RequestBody EmployeeUserSaveDTO command) {
        return ApiResponse.success(tenantManagementService.saveEmployee(command));
    }

    @PutMapping("/update")
    @Operation(summary = "更新员工")
    public ApiResponse<?> update(@Valid @RequestBody EmployeeUserSaveDTO command) {
        return ApiResponse.success(tenantManagementService.updateEmployee(command));
    }

    @DeleteMapping("/delete")
    @Operation(summary = "删除员工")
    public ApiResponse<Void> delete(@RequestParam String userId) {
        tenantManagementService.deleteEmployee(userId);
        return ApiResponse.success(null);
    }
}
