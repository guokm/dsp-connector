package org.tds.enterprise.foundation.integration.wallet.contract.vo;

import java.math.BigDecimal;
import java.util.Map;

/**
 * 钱包结算对账摘要。
 */
public record WalletSettlementSummaryVO(
        long totalRecords,
        long reconciledRecords,
        long exceptionRecords,
        BigDecimal totalAmount,
        Map<String, Long> statusCounts) {
}
