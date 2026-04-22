package org.tds.enterprise.foundation.integration.wallet.contract.vo;

/**
 * 钱包结算异常申诉视图。
 */
public record WalletSettlementAppealRequestVO(
        String appealRequestId,
        String settlementRecordId,
        String statementId,
        String partnerOrgId,
        String requesterName,
        String requesterType,
        String reason,
        String appealStatus,
        String resolverName,
        String appealResult,
        String appealComment,
        String resolvedAt,
        String createdAt) {
}
