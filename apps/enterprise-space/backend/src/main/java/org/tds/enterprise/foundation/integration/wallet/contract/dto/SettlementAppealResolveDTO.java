package org.tds.enterprise.foundation.integration.wallet.contract.dto;

/**
 * 钱包结算异常申诉处理请求。
 */
public record SettlementAppealResolveDTO(
        String appealRequestId,
        String appealResult,
        String appealComment) {
}
