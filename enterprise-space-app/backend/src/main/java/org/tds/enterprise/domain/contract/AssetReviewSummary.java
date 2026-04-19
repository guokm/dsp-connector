package org.tds.enterprise.domain.contract;

public record AssetReviewSummary(
        String assetCode,
        String assetName,
        String ownerOrg,
        String tenantCode,
        String publishStatus,
        String approvalStatus,
        String deliveryMode,
        String submittedAt,
        String currentReviewer,
        String reviewComment
) {
}
