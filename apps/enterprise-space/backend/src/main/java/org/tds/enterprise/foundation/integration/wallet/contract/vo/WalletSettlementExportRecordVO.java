package org.tds.enterprise.foundation.integration.wallet.contract.vo;

/**
 * 钱包结算导出记录视图。
 */
public record WalletSettlementExportRecordVO(
        String exportId,
        String exportType,
        String statementId,
        String settlementRecordId,
        String partnerOrgId,
        String billPeriod,
        String currency,
        String fileName,
        String fileFormat,
        String exportStatus,
        String downloadUrl,
        String requesterName,
        String generatedAt,
        String createdAt) {
}
