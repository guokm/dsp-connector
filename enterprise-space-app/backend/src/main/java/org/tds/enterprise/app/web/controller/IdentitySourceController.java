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
import org.tds.enterprise.domain.tenant.contract.dto.IdentitySourceSaveDTO;
import org.tds.enterprise.foundation.api.ApiResponse;
import org.tds.enterprise.foundation.contract.dto.PageQueryDTO;

/**
 * 身份源配置接口。
 */
@RestController
@RequestMapping("/api/enterprise-space/identity-source")
@Tag(name = "身份源配置", description = "租户身份源管理接口")
public class IdentitySourceController {
    private final TenantManagementService tenantManagementService;

    public IdentitySourceController(TenantManagementService tenantManagementService) {
        this.tenantManagementService = tenantManagementService;
    }

    @PostMapping("/list")
    @Operation(summary = "分页查询身份源")
    public ApiResponse<?> list(@RequestBody(required = false) PageQueryDTO queryDTO) {
        return ApiResponse.success(tenantManagementService.listIdentitySources(queryDTO));
    }

    @PostMapping("/save")
    @Operation(summary = "新增身份源")
    public ApiResponse<?> save(@Valid @RequestBody IdentitySourceSaveDTO command) {
        return ApiResponse.success(tenantManagementService.saveIdentitySource(command));
    }

    @PutMapping("/update")
    @Operation(summary = "更新身份源")
    public ApiResponse<?> update(@Valid @RequestBody IdentitySourceSaveDTO command) {
        return ApiResponse.success(tenantManagementService.updateIdentitySource(command));
    }
}
