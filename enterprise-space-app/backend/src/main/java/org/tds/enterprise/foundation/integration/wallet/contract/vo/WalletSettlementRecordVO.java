package org.tds.enterprise.foundation.integration.wallet.contract.vo;

import java.math.BigDecimal;

/**
 * 钱包结算台账视图对象。
 */
public record WalletSettlementRecordVO(
        String settlementRecordId,
        String businessType,
        String businessId,
        String partnerOrgId,
        String walletUserId,
        String settlementId,
        String settlementStatus,
        String rewardStatus,
        BigDecimal amount,
        String currency,
        String errorMessage,
        String updatedAt) {
}
