package org.tds.enterprise.foundation.integration.wallet.contract.vo;

import java.math.BigDecimal;

/**
 * 钱包账单视图。
 */
public record WalletBillingStatementVO(
        String statementId,
        String statementNo,
        String partnerOrgId,
        String walletUserId,
        String subjectType,
        String billPeriod,
        String billCycle,
        String currency,
        Integer recordCount,
        BigDecimal totalAmount,
        BigDecimal settledAmount,
        BigDecimal pendingAmount,
        BigDecimal exceptionAmount,
        String statementStatus,
        String generatedBy,
        String generatedAt,
        String updatedAt) {
}
