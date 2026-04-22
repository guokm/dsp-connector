package org.tds.enterprise.foundation.integration.wallet.contract.dto;

/**
 * 钱包账单生成请求。
 */
public record SettlementStatementGenerateDTO(
        String partnerOrgId,
        String billPeriod,
        String billCycle,
        String currency) {
}
