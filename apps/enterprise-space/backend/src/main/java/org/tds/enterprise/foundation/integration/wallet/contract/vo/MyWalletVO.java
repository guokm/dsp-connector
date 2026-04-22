package org.tds.enterprise.foundation.integration.wallet.contract.vo;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * 当前主体钱包聚合视图。
 */
public record MyWalletVO(
        String subjectType,
        String tenantId,
        String orgId,
        String orgName,
        String partnerOrgId,
        String organizationName,
        String walletUserId,
        String walletStatus,
        Integer settlementRatioBps,
        String ledgerSource,
        String ledgerSourceMessage,
        BigDecimal balanceAmount,
        BigDecimal totalAmount,
        BigDecimal settledAmount,
        BigDecimal pendingAmount,
        BigDecimal exceptionAmount,
        String currency,
        long totalRecords,
        long reconciledRecords,
        long exceptionRecords,
        Map<String, Long> statusCounts,
        List<WalletSettlementRecordVO> recentRecords,
        String lastSyncTime) {
}
