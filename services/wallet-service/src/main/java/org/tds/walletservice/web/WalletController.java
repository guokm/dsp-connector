package org.tds.walletservice.web;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import org.tds.walletservice.api.WalletAccountRequest;
import org.tds.walletservice.api.WalletRechargeRequest;
import org.tds.walletservice.api.WalletSettlementRequest;
import org.tds.walletservice.service.WalletApplicationService;

import java.util.Map;

@RestController
@RequestMapping("/api/wallet")
public class WalletController {
    // 钱包服务既给 Connector 调用，也预留给业务系统直连，因此接口保持稳定的 REST 形态。
    private final WalletApplicationService walletApplicationService;

    public WalletController(WalletApplicationService walletApplicationService) {
        this.walletApplicationService = walletApplicationService;
    }

    @GetMapping("/status")
    public Object status() {
        return walletApplicationService.status();
    }

    @PostMapping("/wallets")
    public Object upsertWallet(@RequestBody WalletAccountRequest request) {
        requireEnabled();
        return walletApplicationService.upsertWallet(request);
    }

    @GetMapping("/wallets")
    public Object wallets(@RequestParam(required = false) String walletUserId,
            @RequestParam(required = false) String connectorDid,
            @RequestParam(required = false) String connectorId,
            @RequestParam(defaultValue = "0") int offset,
            @RequestParam(defaultValue = "10") int limit) {
        requireEnabled();
        var normalizedOffset = Math.max(0, offset);
        var normalizedLimit = Math.max(1, limit);
        return Map.of(
                "walletUserId", walletUserId == null ? "" : walletUserId,
                "connectorDid", connectorDid == null ? "" : connectorDid,
                "connectorId", connectorId == null ? "" : connectorId,
                "offset", normalizedOffset,
                "limit", normalizedLimit,
                "total", walletApplicationService.countWallets(walletUserId, connectorId, connectorDid),
                "items", walletApplicationService.findWallets(walletUserId, connectorId, connectorDid, normalizedOffset, normalizedLimit)
        );
    }

    @GetMapping("/wallets/{walletUserId}")
    public Object wallet(@PathVariable String walletUserId,
            @RequestParam(required = false) String connectorDid,
            @RequestParam(required = false) String connectorId) {
        requireEnabled();
        var wallet = walletApplicationService.findWallet(walletUserId, connectorId, connectorDid);
        if (wallet == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND,
                    "No wallet found for walletUserId=" + walletUserId
                            + (connectorDid == null || connectorDid.isBlank() ? "" : " connectorDid=" + connectorDid)
                            + (connectorId == null || connectorId.isBlank() ? "" : " connectorId=" + connectorId));
        }
        return wallet;
    }

    @GetMapping("/wallet-settlements")
    public Object walletSettlements(@RequestParam(required = false) String walletUserId,
            @RequestParam(required = false) String connectorDid,
            @RequestParam(required = false) String connectorId,
            @RequestParam(defaultValue = "0") int offset,
            @RequestParam(defaultValue = "10") int limit) {
        requireEnabled();
        var normalizedOffset = Math.max(0, offset);
        var normalizedLimit = Math.max(1, limit);
        return Map.of(
                "walletUserId", walletUserId == null ? "" : walletUserId,
                "connectorDid", connectorDid == null ? "" : connectorDid,
                "connectorId", connectorId == null ? "" : connectorId,
                "offset", normalizedOffset,
                "limit", normalizedLimit,
                "total", walletApplicationService.countSettlements(walletUserId, connectorId, connectorDid),
                "items", walletApplicationService.findSettlements(walletUserId, connectorId, connectorDid, normalizedOffset, normalizedLimit)
        );
    }

    @GetMapping("/wallet-settlements/{settlementId}")
    public Object walletSettlement(@PathVariable String settlementId) {
        requireEnabled();
        var record = walletApplicationService.findSettlement(settlementId);
        if (record == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND,
                    "No wallet settlement found for settlementId=" + settlementId);
        }
        return record;
    }

    @PostMapping("/wallet-settlements/trigger")
    public Object triggerWalletSettlement(@RequestBody WalletSettlementRequest request) {
        requireEnabled();
        return walletApplicationService.recordSettlement(request);
    }

    @PostMapping("/wallet-recharges")
    public Object createWalletRecharge(@RequestBody WalletRechargeRequest request) {
        requireEnabled();
        return walletApplicationService.recordRecharge(request);
    }

    @GetMapping("/wallet-recharges")
    public Object walletRecharges(@RequestParam(required = false) String walletUserId,
            @RequestParam(required = false) String walletDid,
            @RequestParam(required = false) String connectorDid,
            @RequestParam(required = false) String connectorId,
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "0") int offset,
            @RequestParam(defaultValue = "10") int limit) {
        requireEnabled();
        var normalizedOffset = Math.max(0, offset);
        var normalizedLimit = Math.max(1, limit);
        return Map.of(
                "walletUserId", walletUserId == null ? "" : walletUserId,
                "walletDid", walletDid == null ? "" : walletDid,
                "connectorDid", connectorDid == null ? "" : connectorDid,
                "connectorId", connectorId == null ? "" : connectorId,
                "status", status == null ? "" : status,
                "offset", normalizedOffset,
                "limit", normalizedLimit,
                "total", walletApplicationService.countRecharges(walletUserId, walletDid, connectorId, connectorDid, status),
                "items", walletApplicationService.findRecharges(walletUserId, walletDid, connectorId, connectorDid, status, normalizedOffset, normalizedLimit)
        );
    }

    @GetMapping("/wallet-recharges/{rechargeId}")
    public Object walletRecharge(@PathVariable String rechargeId) {
        requireEnabled();
        var record = walletApplicationService.findRecharge(rechargeId);
        if (record == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND,
                    "No wallet recharge found for rechargeId=" + rechargeId);
        }
        return record;
    }

    private void requireEnabled() {
        if (!walletApplicationService.isEnabled()) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Wallet service is disabled");
        }
    }
}
