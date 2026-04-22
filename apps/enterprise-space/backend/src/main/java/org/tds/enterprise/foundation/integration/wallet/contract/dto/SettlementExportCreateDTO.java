package org.tds.enterprise.foundation.integration.wallet.contract.dto;

/**
 * 钱包结算单据导出请求。
 */
public record SettlementExportCreateDTO(
        String exportType,
        String statementId,
        String settlementRecordId,
        String fileFormat) {
}
