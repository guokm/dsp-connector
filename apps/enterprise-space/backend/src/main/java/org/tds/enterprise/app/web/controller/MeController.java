package org.tds.enterprise.app.web.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.tds.enterprise.domain.identity.application.IdentityApplicationService;
import org.tds.enterprise.foundation.api.ApiResponse;

/**
 * 当前用户信息接口。
 */
@RestController
@RequestMapping("/api/enterprise-space/me")
@Tag(name = "当前用户", description = "当前会话与个人资料接口")
public class MeController {
    private final IdentityApplicationService identityApplicationService;

    public MeController(IdentityApplicationService identityApplicationService) {
        this.identityApplicationService = identityApplicationService;
    }

    @GetMapping("/profile")
    @Operation(summary = "查询当前用户信息")
    public ApiResponse<?> profile() {
        return ApiResponse.success(identityApplicationService.currentProfile());
    }

    @PostMapping("/menu/list")
    @Operation(summary = "查询当前用户菜单")
    public ApiResponse<?> menuList() {
        return ApiResponse.success(identityApplicationService.currentMenus());
    }

    @PostMapping("/permission/list")
    @Operation(summary = "查询当前用户权限点")
    public ApiResponse<?> permissionList() {
        return ApiResponse.success(identityApplicationService.currentPermissions());
    }
}
