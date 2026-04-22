package org.tds.enterprise.foundation.integration.wallet.contract.vo;

/**
 * 钱包结算复核申请视图。
 */
public record WalletSettlementReviewRequestVO(
        String reviewRequestId,
        String settlementRecordId,
        String partnerOrgId,
        String requesterName,
        String requesterType,
        String reason,
        String reviewStatus,
        String reviewerName,
        String reviewResult,
        String reviewComment,
        String resolvedAt,
        String createdAt) {
}
