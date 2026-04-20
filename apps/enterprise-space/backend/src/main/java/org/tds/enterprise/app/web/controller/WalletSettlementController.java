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

/**
 * 钱包结算台账接口。
 */
@Tag(name = "钱包结算")
@RestController
@RequestMapping("/api/enterprise-space/wallet-settlement")
public class WalletSettlementController {
    private final WalletSettlementManagementService walletSettlementManagementService;

    public WalletSettlementController(WalletSettlementManagementService walletSettlementManagementService) {
        this.walletSettlementManagementService = walletSettlementManagementService;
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
}
