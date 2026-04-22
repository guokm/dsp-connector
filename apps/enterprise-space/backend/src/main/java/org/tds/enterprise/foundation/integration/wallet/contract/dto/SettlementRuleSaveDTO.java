package org.tds.enterprise.foundation.integration.wallet.contract.dto;

import java.math.BigDecimal;

/**
 * 钱包结算规则保存请求。
 */
public record SettlementRuleSaveDTO(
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
        String effectiveTo) {
}
