package org.tds.enterprise.app.web.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.tds.enterprise.domain.tenant.application.TenantManagementService;
import org.tds.enterprise.domain.tenant.contract.dto.TenantApplicationSaveDTO;
import org.tds.enterprise.foundation.api.ApiResponse;
import org.tds.enterprise.foundation.contract.dto.PageQueryDTO;

/**
 * 租户应用绑定接口。
 */
@RestController
@RequestMapping("/api/enterprise-space/tenant-application")
@Tag(name = "租户应用绑定", description = "租户与应用授权管理接口")
public class TenantApplicationController {
    private final TenantManagementService tenantManagementService;

    public TenantApplicationController(TenantManagementService tenantManagementService) {
        this.tenantManagementService = tenantManagementService;
    }

    @PostMapping("/list")
    @Operation(summary = "分页查询租户应用绑定")
    public ApiResponse<?> list(@RequestBody(required = false) PageQueryDTO queryDTO) {
        return ApiResponse.success(tenantManagementService.listTenantApplications(queryDTO));
    }

    @PostMapping("/save")
    @Operation(summary = "新增租户应用绑定")
    public ApiResponse<?> save(@Valid @RequestBody TenantApplicationSaveDTO command) {
        return ApiResponse.success(tenantManagementService.saveTenantApplication(command));
    }

    @PutMapping("/update")
    @Operation(summary = "更新租户应用绑定")
    public ApiResponse<?> update(@Valid @RequestBody TenantApplicationSaveDTO command) {
        return ApiResponse.success(tenantManagementService.updateTenantApplication(command));
    }
}
