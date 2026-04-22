package org.tds.enterprise.app.web.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.tds.enterprise.domain.identity.application.IdentityApplicationService;
import org.tds.enterprise.domain.trust.application.TrustProfileQueryService;
import org.tds.enterprise.foundation.api.ApiResponse;
import org.tds.enterprise.foundation.contract.dto.PageQueryDTO;
import org.tds.enterprise.foundation.integration.wallet.application.MyWalletQueryService;
import org.tds.enterprise.foundation.integration.wallet.contract.dto.SettlementAppealRequestDTO;
import org.tds.enterprise.foundation.integration.wallet.contract.dto.SettlementReviewRequestDTO;

/**
 * 当前用户信息接口。
 */
@RestController
@RequestMapping("/api/enterprise-space/me")
@Tag(name = "当前用户", description = "当前会话与个人资料接口")
public class MeController {
    private final IdentityApplicationService identityApplicationService;
    private final TrustProfileQueryService trustProfileQueryService;
    private final MyWalletQueryService myWalletQueryService;

    public MeController(
            IdentityApplicationService identityApplicationService,
            TrustProfileQueryService trustProfileQueryService,
            MyWalletQueryService myWalletQueryService) {
        this.identityApplicationService = identityApplicationService;
        this.trustProfileQueryService = trustProfileQueryService;
        this.myWalletQueryService = myWalletQueryService;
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

    @GetMapping("/trust-profile")
    @Operation(summary = "查询我的可信身份")
    public ApiResponse<?> trustProfile() {
        return ApiResponse.success(trustProfileQueryService.currentTrustProfile());
    }

    @PostMapping("/trust-profile/refresh")
    @Operation(summary = "刷新我的可信身份")
    public ApiResponse<?> refreshTrustProfile() {
        return ApiResponse.success(trustProfileQueryService.refreshCurrentTrustProfile());
    }

    @PostMapping("/credential/verify")
    @Operation(summary = "校验我的可信身份凭证")
    public ApiResponse<?> verifyCredential(@RequestParam String credentialId) {
        return ApiResponse.success(trustProfileQueryService.verifyCurrentCredential(credentialId));
    }

    @PostMapping("/credential/renew-request")
    @Operation(summary = "发起我的可信身份凭证续期申请")
    public ApiResponse<?> requestCredentialRenewal(@RequestParam String credentialId) {
        return ApiResponse.success(trustProfileQueryService.requestCredentialRenewal(credentialId));
    }

    @GetMapping("/sts-grants")
    @Operation(summary = "查询我的 STS 访问授权")
    public ApiResponse<?> stsGrants(PageQueryDTO queryDTO) {
        return ApiResponse.success(trustProfileQueryService.currentStsGrants(queryDTO));
    }

    @GetMapping("/wallet")
    @Operation(summary = "查询我的钱包")
    public ApiResponse<?> wallet() {
        return ApiResponse.success(myWalletQueryService.currentWallet());
    }

    @PostMapping("/wallet/sync")
    @Operation(summary = "同步我的钱包")
    public ApiResponse<?> syncWallet() {
        return ApiResponse.success(myWalletQueryService.syncCurrentWallet());
    }

    @PostMapping("/wallet/reconcile")
    @Operation(summary = "执行我的钱包对账")
    public ApiResponse<?> reconcileWallet() {
        return ApiResponse.success(myWalletQueryService.reconcileCurrentWallet());
    }

    @PostMapping("/wallet/export")
    @Operation(summary = "审计我的钱包导出动作")
    public ApiResponse<?> exportWallet() {
        return ApiResponse.success(myWalletQueryService.recordCurrentWalletExport());
    }

    @PostMapping("/wallet/settlements/list")
    @Operation(summary = "查询我的钱包结算流水")
    public ApiResponse<?> walletSettlements(@RequestBody(required = false) PageQueryDTO queryDTO) {
        return ApiResponse.success(myWalletQueryService.currentSettlementList(queryDTO));
    }

    @PostMapping("/wallet/settlements/review-request")
    @Operation(summary = "发起我的钱包结算复核")
    public ApiResponse<?> requestSettlementReview(@RequestBody(required = false) SettlementReviewRequestDTO command) {
        return ApiResponse.success(myWalletQueryService.requestSettlementReview(command));
    }

    @PostMapping("/wallet/settlements/appeal-request")
    @Operation(summary = "发起我的钱包结算异常申诉")
    public ApiResponse<?> requestSettlementAppeal(@RequestBody(required = false) SettlementAppealRequestDTO command) {
        return ApiResponse.success(myWalletQueryService.requestSettlementAppeal(command));
    }
}
