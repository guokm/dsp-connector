package org.tds.enterprise.app.web.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.tds.enterprise.domain.tenant.application.TenantManagementService;
import org.tds.enterprise.domain.tenant.contract.dto.TenantSaveDTO;
import org.tds.enterprise.foundation.api.ApiResponse;
import org.tds.enterprise.foundation.contract.dto.PageQueryDTO;

/**
 * 租户管理接口。
 */
@RestController
@RequestMapping("/api/enterprise-space/tenant")
@Tag(name = "租户管理", description = "租户主档管理接口")
public class TenantController {
    private final TenantManagementService tenantManagementService;

    public TenantController(TenantManagementService tenantManagementService) {
        this.tenantManagementService = tenantManagementService;
    }

    @GetMapping("/getById")
    @Operation(summary = "按编号查询租户")
    public ApiResponse<?> getById(@RequestParam String tenantId) {
        return ApiResponse.success(tenantManagementService.getTenantById(tenantId));
    }

    @PostMapping("/list")
    @Operation(summary = "分页查询租户")
    public ApiResponse<?> list(@RequestBody(required = false) PageQueryDTO queryDTO) {
        return ApiResponse.success(tenantManagementService.listTenants(queryDTO));
    }

    @PostMapping("/save")
    @Operation(summary = "新增租户")
    public ApiResponse<?> save(@Valid @RequestBody TenantSaveDTO command) {
        return ApiResponse.success(tenantManagementService.saveTenant(command));
    }

    @PutMapping("/update")
    @Operation(summary = "更新租户")
    public ApiResponse<?> update(@Valid @RequestBody TenantSaveDTO command) {
        return ApiResponse.success(tenantManagementService.updateTenant(command));
    }

    @DeleteMapping("/delete")
    @Operation(summary = "删除租户")
    public ApiResponse<Void> delete(@RequestParam String tenantId) {
        tenantManagementService.deleteTenant(tenantId);
        return ApiResponse.success(null);
    }

    @PostMapping("/enable")
    @Operation(summary = "启用租户")
    public ApiResponse<Void> enable(@RequestParam String tenantId) {
        tenantManagementService.enableTenant(tenantId);
        return ApiResponse.success(null);
    }

    @PostMapping("/disable")
    @Operation(summary = "停用租户")
    public ApiResponse<Void> disable(@RequestParam String tenantId) {
        tenantManagementService.disableTenant(tenantId);
        return ApiResponse.success(null);
    }
}
