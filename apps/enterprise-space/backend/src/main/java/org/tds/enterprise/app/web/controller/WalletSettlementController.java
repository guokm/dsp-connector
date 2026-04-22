package org.tds.enterprise.app.web.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.tds.enterprise.foundation.api.ApiResponse;
import org.tds.enterprise.foundation.contract.dto.PageQueryDTO;
import org.tds.enterprise.foundation.integration.wallet.application.WalletSettlementManagementService;
import org.tds.enterprise.foundation.integration.wallet.application.WalletSettlementFinanceService;
import org.tds.enterprise.foundation.integration.wallet.application.MyWalletQueryService;
import org.tds.enterprise.foundation.integration.wallet.contract.dto.SettlementAppealResolveDTO;
import org.tds.enterprise.foundation.integration.wallet.contract.dto.SettlementExportCreateDTO;
import org.tds.enterprise.foundation.integration.wallet.contract.dto.SettlementRuleSaveDTO;
import org.tds.enterprise.foundation.integration.wallet.contract.dto.SettlementReviewResolveDTO;
import org.tds.enterprise.foundation.integration.wallet.contract.dto.SettlementStatementGenerateDTO;

/**
 * 钱包结算台账接口。
 */
@Tag(name = "钱包结算")
@RestController
@RequestMapping("/api/enterprise-space/wallet-settlement")
public class WalletSettlementController {
    private final WalletSettlementManagementService walletSettlementManagementService;
    private final MyWalletQueryService myWalletQueryService;
    private final WalletSettlementFinanceService walletSettlementFinanceService;

    public WalletSettlementController(
            WalletSettlementManagementService walletSettlementManagementService,
            MyWalletQueryService myWalletQueryService,
            WalletSettlementFinanceService walletSettlementFinanceService) {
        this.walletSettlementManagementService = walletSettlementManagementService;
        this.myWalletQueryService = myWalletQueryService;
        this.walletSettlementFinanceService = walletSettlementFinanceService;
    }

    @Operation(summary = "查询钱包结算台账")
    @PostMapping("/list")
    public ApiResponse<?> list(@RequestBody(required = false) PageQueryDTO queryDTO) {
        return ApiResponse.success(walletSettlementManagementService.list(queryDTO));
    }

    @Operation(summary = "查询钱包结算对账摘要")
    @PostMapping("/summary")
    public ApiResponse<?> summary() {
        return ApiResponse.success(walletSettlementManagementService.summary());
    }

    @Operation(summary = "执行钱包结算批量对账")
    @PostMapping("/reconcileAll")
    public ApiResponse<?> reconcileAll() {
        return ApiResponse.success(walletSettlementManagementService.reconcileAll());
    }

    @Operation(summary = "查询钱包结算复核申请")
    @PostMapping("/review/list")
    public ApiResponse<?> reviewList(@RequestBody(required = false) PageQueryDTO queryDTO) {
        return ApiResponse.success(myWalletQueryService.reviewRequests(queryDTO));
    }

    @Operation(summary = "处理钱包结算复核申请")
    @PostMapping("/review/resolve")
    public ApiResponse<?> resolveReview(@RequestBody(required = false) SettlementReviewResolveDTO command) {
        return ApiResponse.success(myWalletQueryService.resolveReviewRequest(command));
    }

    @Operation(summary = "生成钱包账单")
    @PostMapping("/statement/generate")
    public ApiResponse<?> generateStatement(@RequestBody(required = false) SettlementStatementGenerateDTO command) {
        return ApiResponse.success(walletSettlementFinanceService.generateStatement(command));
    }

    @Operation(summary = "查询钱包账单中心")
    @PostMapping("/statement/list")
    public ApiResponse<?> statementList(@RequestBody(required = false) PageQueryDTO queryDTO) {
        return ApiResponse.success(walletSettlementFinanceService.statementList(queryDTO));
    }

    @Operation(summary = "创建钱包结算导出记录")
    @PostMapping("/export/create")
    public ApiResponse<?> createExport(@RequestBody(required = false) SettlementExportCreateDTO command) {
        return ApiResponse.success(walletSettlementFinanceService.createExport(command));
    }

    @Operation(summary = "查询钱包结算导出记录")
    @PostMapping("/export/list")
    public ApiResponse<?> exportList(@RequestBody(required = false) PageQueryDTO queryDTO) {
        return ApiResponse.success(walletSettlementFinanceService.exportList(queryDTO));
    }

    @Operation(summary = "查询钱包结算异常申诉")
    @PostMapping("/appeal/list")
    public ApiResponse<?> appealList(@RequestBody(required = false) PageQueryDTO queryDTO) {
        return ApiResponse.success(walletSettlementFinanceService.appealList(queryDTO));
    }

    @Operation(summary = "处理钱包结算异常申诉")
    @PostMapping("/appeal/resolve")
    public ApiResponse<?> resolveAppeal(@RequestBody(required = false) SettlementAppealResolveDTO command) {
        return ApiResponse.success(walletSettlementFinanceService.resolveAppeal(command));
    }

    @Operation(summary = "保存钱包结算规则")
    @PostMapping("/rule/save")
    public ApiResponse<?> saveRule(@RequestBody(required = false) SettlementRuleSaveDTO command) {
        return ApiResponse.success(walletSettlementFinanceService.saveRule(command));
    }

    @Operation(summary = "查询钱包结算规则")
    @PostMapping("/rule/list")
    public ApiResponse<?> ruleList(@RequestBody(required = false) PageQueryDTO queryDTO) {
        return ApiResponse.success(walletSettlementFinanceService.ruleList(queryDTO));
    }

    @Operation(summary = "查询机构、用户、应用三级钱包视图")
    @PostMapping("/subject-wallets")
    public ApiResponse<?> subjectWallets(@RequestBody(required = false) PageQueryDTO queryDTO) {
        return ApiResponse.success(walletSettlementFinanceService.subjectWalletViews(queryDTO));
    }
}
