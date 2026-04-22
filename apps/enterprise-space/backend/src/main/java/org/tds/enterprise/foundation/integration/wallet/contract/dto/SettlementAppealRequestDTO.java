package org.tds.enterprise.foundation.integration.wallet.contract.dto;

/**
 * 钱包结算异常申诉请求。
 */
public record SettlementAppealRequestDTO(
        String settlementRecordId,
        String statementId,
        String reason) {
}
