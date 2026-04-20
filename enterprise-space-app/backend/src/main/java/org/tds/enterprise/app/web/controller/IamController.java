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
import org.tds.enterprise.domain.identity.contract.dto.IdentitySourceAuthorizeDTO;
import org.tds.enterprise.domain.identity.contract.dto.IdentitySourceCallbackDTO;
import org.tds.enterprise.domain.identity.contract.dto.IdentitySourceMockCallbackDTO;
import org.tds.enterprise.domain.identity.contract.dto.LoginDTO;
import org.tds.enterprise.domain.identity.contract.dto.MfaChallengeDTO;
import org.tds.enterprise.domain.identity.contract.dto.RefreshTokenRequestDTO;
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

    @PostMapping("/mfa/challenge")
    @Operation(summary = "创建 MFA 挑战", description = "生成一次性动态验证码，演示环境返回 demoCode，生产可替换短信、邮件或 TOTP")
    public ApiResponse<?> createMfaChallenge(@Valid @RequestBody MfaChallengeDTO command) {
        return ApiResponse.success(identityApplicationService.createMfaChallenge(command));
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
    @Operation(summary = "刷新会话", description = "基于独立刷新令牌轮换访问令牌")
    public ApiResponse<?> refreshToken(@Valid @RequestBody RefreshTokenRequestDTO requestDTO) {
        return ApiResponse.success(identityApplicationService.refreshToken(requestDTO));
    }

    @PostMapping("/idp/list")
    @Operation(summary = "查询租户身份源列表")
    public ApiResponse<?> idpList(
            @RequestParam(required = false) String tenantId,
            @RequestParam(required = false) String tenantCode) {
        return ApiResponse.success(identityApplicationService.listIdentitySources(tenantCode == null || tenantCode.isBlank() ? tenantId : tenantCode));
    }

    @PostMapping("/idp/authorize")
    @Operation(summary = "发起身份源授权", description = "为 OIDC / OAuth2 等跳转登录模式创建一次性登录票据")
    public ApiResponse<?> authorizeIdp(@Valid @RequestBody IdentitySourceAuthorizeDTO command) {
        return ApiResponse.success(identityApplicationService.authorizeIdentitySource(command));
    }

    @PostMapping("/idp/mockCallback")
    @Operation(summary = "模拟身份源回调", description = "演示环境下根据登录票据完成外部身份源登录")
    public ApiResponse<?> mockCallback(@Valid @RequestBody IdentitySourceMockCallbackDTO command) {
        return ApiResponse.success(identityApplicationService.completeIdentitySourceMockCallback(command));
    }

    @PostMapping("/idp/callback")
    @Operation(summary = "真实身份源回调", description = "根据 OIDC / OAuth2 state 与 code 换取外部用户信息并创建应用会话")
    public ApiResponse<?> callback(@Valid @RequestBody IdentitySourceCallbackDTO command) {
        return ApiResponse.success(identityApplicationService.completeIdentitySourceCallback(command));
    }
}
