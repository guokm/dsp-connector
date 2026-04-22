package org.tds.enterprise.foundation.integration.wallet.contract.vo;

import java.math.BigDecimal;

/**
 * 机构、用户、应用三级钱包视图。
 */
public record WalletSubjectViewVO(
        String subjectId,
        String subjectType,
        String subjectName,
        String partnerOrgId,
        String walletUserId,
        String walletStatus,
        String currency,
        BigDecimal balanceAmount,
        BigDecimal pendingAmount,
        BigDecimal exceptionAmount,
        Integer recordCount,
        String ledgerSource,
        String lastSyncTime) {
}
