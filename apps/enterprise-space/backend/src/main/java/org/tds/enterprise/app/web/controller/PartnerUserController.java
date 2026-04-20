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
import org.tds.enterprise.domain.partner.application.PartnerManagementService;
import org.tds.enterprise.domain.partner.contract.dto.PartnerUserSaveDTO;
import org.tds.enterprise.foundation.api.ApiResponse;
import org.tds.enterprise.foundation.contract.dto.PageQueryDTO;

/**
 * 伙伴用户接口。
 */
@RestController
@RequestMapping("/api/enterprise-space/partner-user")
@Tag(name = "伙伴用户", description = "伙伴用户管理接口")
public class PartnerUserController {
    private final PartnerManagementService partnerManagementService;

    public PartnerUserController(PartnerManagementService partnerManagementService) {
        this.partnerManagementService = partnerManagementService;
    }

    @PostMapping("/list")
    @Operation(summary = "分页查询伙伴用户")
    public ApiResponse<?> list(@RequestBody(required = false) PageQueryDTO queryDTO) {
        return ApiResponse.success(partnerManagementService.listUsers(queryDTO));
    }

    @PostMapping("/save")
    @Operation(summary = "新增伙伴用户")
    public ApiResponse<?> save(@Valid @RequestBody PartnerUserSaveDTO command) {
        return ApiResponse.success(partnerManagementService.saveUser(command));
    }

    @PutMapping("/update")
    @Operation(summary = "更新伙伴用户")
    public ApiResponse<?> update(@Valid @RequestBody PartnerUserSaveDTO command) {
        return ApiResponse.success(partnerManagementService.updateUser(command));
    }

    @DeleteMapping("/delete")
    @Operation(summary = "删除伙伴用户")
    public ApiResponse<Void> delete(@RequestParam String partnerUserId) {
        partnerManagementService.deleteUser(partnerUserId);
        return ApiResponse.success(null);
    }

    @PostMapping("/resetPassword")
    @Operation(summary = "重置伙伴用户密码")
    public ApiResponse<Void> resetPassword(@RequestParam String partnerUserId, @RequestParam String password) {
        partnerManagementService.resetPassword(partnerUserId, password);
        return ApiResponse.success(null);
    }
}
