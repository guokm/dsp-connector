package org.tds.enterprise.domain.contract;

public record PartnerInvitationSummary(
        String invitationCode,
        String tenantCode,
        String orgName,
        String contactName,
        String contactEmail,
        String role,
        String invitationStatus,
        String createdAt
) {
}
