package org.tds.enterprise.foundation.integration.wallet.contract.vo;

import java.math.BigDecimal;

/**
 * 钱包结算规则视图。
 */
public record WalletSettlementRuleVO(
        String ruleId,
        String partnerOrgId,
        String subjectType,
        String currency,
        String billCycle,
        Integer settlementRatioBps,
        BigDecimal minSettlementAmount,
        Boolean autoReconcileFlag,
        Boolean multiCurrencyFlag,
        String status,
        String effectiveFrom,
        String effectiveTo,
        String updatedBy,
        String updatedAt) {
}
