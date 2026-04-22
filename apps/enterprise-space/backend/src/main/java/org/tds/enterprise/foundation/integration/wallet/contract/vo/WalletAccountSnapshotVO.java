package org.tds.enterprise.foundation.integration.wallet.contract.vo;

import java.math.BigDecimal;

/**
 * 钱包账户展示快照。
 */
public record WalletAccountSnapshotVO(
        String walletUserId,
        String ownerSubjectId,
        String ownerType,
        String walletStatus,
        String currency,
        BigDecimal availableBalance,
        BigDecimal frozenBalance,
        BigDecimal pendingAmount,
        String lastSyncedAt,
        String source,
        String rawSummary) {
}
