package org.tds.enterprise.foundation.integration.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import org.springframework.stereotype.Service;
import org.tds.enterprise.foundation.integration.client.TdsWalletClient;
import org.tds.enterprise.foundation.integration.config.TdsIntegrationProperties;
import org.tds.enterprise.foundation.integration.context.TdsRequestContextBuilder;
import org.tds.enterprise.foundation.integration.log.IntegrationAuditLogger;
import org.tds.enterprise.foundation.integration.log.IntegrationAuditRecord;
import org.tds.sdk.TdsTypedSpaceClient;

/**
 * 钱包账号同步服务。
 */
@Service
public class TdsWalletIntegrationService {
    private final TdsWalletClient walletClient;
    private final TdsIntegrationProperties integrationProperties;
    private final TdsRequestContextBuilder requestContextBuilder;
    private final IntegrationAuditLogger auditLogger;

    public TdsWalletIntegrationService(
            TdsWalletClient walletClient,
            TdsIntegrationProperties integrationProperties,
            TdsRequestContextBuilder requestContextBuilder,
            IntegrationAuditLogger auditLogger) {
        this.walletClient = walletClient;
        this.integrationProperties = integrationProperties;
        this.requestContextBuilder = requestContextBuilder;
        this.auditLogger = auditLogger;
    }

    public PartnerWalletSyncResult ensurePartnerWallet(String partnerOrgId, String organizationName, String did) {
        var context = requestContextBuilder.buildCurrent();
        var start = System.currentTimeMillis();
        var walletUserId = "wallet-" + partnerOrgId;
        var walletAddress = deterministicWalletAddress(walletUserId, did, partnerOrgId);
        try {
            var response = walletClient.upsertWallet(new TdsTypedSpaceClient.WalletAccountRequest(
                    walletUserId,
                    did,
                    walletAddress,
                    integrationProperties.getConnectorDid(),
                    context.tenantId(),
                    "enterprise-space-app",
                    organizationName + " 结算钱包",
                    partnerOrgId,
                    10000,
                    Boolean.TRUE));
            var result = new PartnerWalletSyncResult(
                    response == null || response.walletUserId() == null ? walletUserId : response.walletUserId(),
                    "READY",
                    response == null || response.settlementRatioBps() == null ? 10000 : response.settlementRatioBps(),
                    null);
            auditLogger.log(new IntegrationAuditRecord(
                    context.requestId(),
                    context.tenantId(),
                    context.orgId(),
                    context.userId(),
                    "PARTNER_WALLET",
                    partnerOrgId,
                    "TDS",
                    "upsertWallet",
                    "walletUserId=%s,did=%s,walletAddress=%s".formatted(walletUserId, did, walletAddress),
                    "walletStatus=%s".formatted(result.walletStatus()),
                    true,
                    null,
                    System.currentTimeMillis() - start));
            return result;
        } catch (RuntimeException exception) {
            auditLogger.log(new IntegrationAuditRecord(
                    context.requestId(),
                    context.tenantId(),
                    context.orgId(),
                    context.userId(),
                    "PARTNER_WALLET",
                    partnerOrgId,
                    "TDS",
                    "upsertWallet",
                    "walletUserId=%s,did=%s,walletAddress=%s".formatted(walletUserId, did, walletAddress),
                    null,
                    false,
                    exception.getMessage(),
                    System.currentTimeMillis() - start));
            return new PartnerWalletSyncResult(walletUserId, "FAILED", 10000, exception.getMessage());
        }
    }

    public TdsTypedSpaceClient.WalletAccountRecord getWalletAccount(String walletUserId) {
        var context = requestContextBuilder.buildCurrent();
        var start = System.currentTimeMillis();
        try {
            var response = walletClient.getWallet(new TdsTypedSpaceClient.WalletLookupRequest(
                    walletUserId,
                    integrationProperties.getConnectorDid(),
                    context.tenantId()));
            auditLogger.log(new IntegrationAuditRecord(
                    context.requestId(),
                    context.tenantId(),
                    context.orgId(),
                    context.userId(),
                    "PARTNER_WALLET",
                    walletUserId,
                    "TDS",
                    "getWallet",
                    "walletUserId=%s".formatted(walletUserId),
                    response == null ? null : "status=%s,balance=%s".formatted(response.status(), response.balance()),
                    response != null,
                    null,
                    System.currentTimeMillis() - start));
            return response;
        } catch (RuntimeException exception) {
            auditLogger.log(new IntegrationAuditRecord(
                    context.requestId(),
                    context.tenantId(),
                    context.orgId(),
                    context.userId(),
                    "PARTNER_WALLET",
                    walletUserId,
                    "TDS",
                    "getWallet",
                    "walletUserId=%s".formatted(walletUserId),
                    null,
                    false,
                    exception.getMessage(),
                    System.currentTimeMillis() - start));
            throw exception;
        }
    }

    public TdsTypedSpaceClient.WalletSettlementListResponse listWalletSettlements(String walletUserId, int limit) {
        return walletClient.listWalletSettlements(new TdsTypedSpaceClient.WalletSettlementListRequest(
                walletUserId,
                integrationProperties.getConnectorDid(),
                requestContextBuilder.buildCurrent().tenantId(),
                limit));
    }

    public TdsTypedSpaceClient.WalletSettlementRecord triggerSettlement(
            org.tds.enterprise.foundation.integration.context.TdsRequestContext context,
            String businessId,
            TdsTypedSpaceClient.WalletSettlementTriggerRequest request) {
        var start = System.currentTimeMillis();
        try {
            var response = walletClient.triggerWalletSettlement(request);
            auditLogger.log(new IntegrationAuditRecord(
                    context.requestId(),
                    context.tenantId(),
                    context.orgId(),
                    context.userId(),
                    "WALLET_SETTLEMENT",
                    businessId,
                    "TDS",
                    "triggerWalletSettlement",
                    summarizeSettlementRequest(request),
                    summarizeSettlementResponse(response),
                    true,
                    null,
                    System.currentTimeMillis() - start));
            return response;
        } catch (RuntimeException exception) {
            auditLogger.log(new IntegrationAuditRecord(
                    context.requestId(),
                    context.tenantId(),
                    context.orgId(),
                    context.userId(),
                    "WALLET_SETTLEMENT",
                    businessId,
                    "TDS",
                    "triggerWalletSettlement",
                    summarizeSettlementRequest(request),
                    null,
                    false,
                    exception.getMessage(),
                    System.currentTimeMillis() - start));
            throw exception;
        }
    }

    private String summarizeSettlementRequest(TdsTypedSpaceClient.WalletSettlementTriggerRequest request) {
        if (request == null) {
            return "settlementRequest=null";
        }
        return "transferId=%s,contractId=%s,assetId=%s,rewardStatus=%s".formatted(
                request.transferId(),
                request.contractId(),
                request.assetId(),
                request.rewardStatus());
    }

    private String summarizeSettlementResponse(TdsTypedSpaceClient.WalletSettlementRecord response) {
        if (response == null) {
            return "settlementResponse=null";
        }
        return "settlementId=%s,status=%s,walletUserId=%s,amount=%s".formatted(
                response.settlementId(),
                response.status(),
                response.walletUserId(),
                response.settlementAmount());
    }

    private String deterministicWalletAddress(String walletUserId, String did, String partnerOrgId) {
        try {
            var raw = "%s:%s:%s".formatted(walletUserId, did == null ? "" : did, partnerOrgId == null ? "" : partnerOrgId);
            var digest = MessageDigest.getInstance("SHA-256").digest(raw.getBytes(StandardCharsets.UTF_8));
            var builder = new StringBuilder("0x");
            for (int index = 0; index < 20; index++) {
                builder.append(String.format("%02x", digest[index]));
            }
            return builder.toString();
        } catch (Exception exception) {
            throw new IllegalStateException("钱包地址生成失败", exception);
        }
    }
}
