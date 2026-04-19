package org.tds.enterprise.domain.contract;

public record PartnerSummary(
        String orgCode,
        String orgName,
        String tenantCode,
        String onboardingStage,
        boolean canPublishAsset,
        int activeUsers,
        String trustedIdentityStatus
) {
}
