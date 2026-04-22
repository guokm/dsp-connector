package org.tds.enterprise.foundation.integration.wallet.contract.dto;

/**
 * 钱包结算复核处理请求。
 */
public record SettlementReviewResolveDTO(
        String reviewRequestId,
        String reviewResult,
        String reviewComment) {
}
