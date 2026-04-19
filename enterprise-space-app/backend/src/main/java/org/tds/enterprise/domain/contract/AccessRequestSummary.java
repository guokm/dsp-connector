package org.tds.enterprise.domain.contract;

public record AccessRequestSummary(
        String requestCode,
        String assetName,
        String applicant,
        String applicantOrg,
        String usagePurpose,
        String approvalStatus,
        String nextAction,
        String submittedAt
) {
}
