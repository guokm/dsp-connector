package org.tds.enterprise.app.web.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.tds.enterprise.domain.identity.application.IdentityApplicationService;
import org.tds.enterprise.domain.identity.contract.dto.LoginDTO;
import org.tds.enterprise.foundation.api.ApiResponse;

/**
 * 身份登录接口。
 */
@RestController
@RequestMapping("/api/enterprise-space/iam")
@Tag(name = "统一身份", description = "登录、登出与身份相关接口")
public class IamController {
    private final IdentityApplicationService identityApplicationService;

    public IamController(IdentityApplicationService identityApplicationService) {
        this.identityApplicationService = identityApplicationService;
    }

    @PostMapping("/login")
    @Operation(summary = "登录", description = "根据租户、账号、密码和用户类型创建应用会话")
    public ApiResponse<?> login(@Valid @RequestBody LoginDTO loginDTO) {
        return ApiResponse.success(identityApplicationService.login(loginDTO));
    }

    @PostMapping("/logout")
    @Operation(summary = "登出", description = "根据当前 Bearer Token 清理应用层会话")
    public ApiResponse<Void> logout(@RequestHeader(name = "Authorization", required = false) String authorization) {
        if (authorization != null && authorization.startsWith("Bearer ")) {
            identityApplicationService.logout(authorization.substring("Bearer ".length()).trim());
        }
        return ApiResponse.success(null);
    }

    @PostMapping("/refreshToken")
    @Operation(summary = "刷新会话", description = "基于当前 Bearer Token 刷新应用会话")
    public ApiResponse<?> refreshToken(@RequestHeader(name = "Authorization", required = false) String authorization) {
        if (authorization == null || !authorization.startsWith("Bearer ")) {
            return ApiResponse.failure("401", "缺少 Bearer Token");
        }
        return ApiResponse.success(identityApplicationService.refreshToken(authorization.substring("Bearer ".length()).trim()));
    }

    @PostMapping("/idp/list")
    @Operation(summary = "查询租户身份源列表")
    public ApiResponse<?> idpList(@RequestParam String tenantId) {
        return ApiResponse.success(identityApplicationService.listIdentitySources(tenantId));
    }
}
