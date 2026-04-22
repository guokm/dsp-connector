package org.tds.enterprise.foundation.integration.wallet.contract.dto;

/**
 * 钱包结算复核请求。
 */
public record SettlementReviewRequestDTO(
        String settlementRecordId,
        String reason) {
}
