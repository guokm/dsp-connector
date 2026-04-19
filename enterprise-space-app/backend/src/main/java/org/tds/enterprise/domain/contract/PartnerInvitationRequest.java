package org.tds.enterprise.domain.contract;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record PartnerInvitationRequest(
        @NotBlank(message = "tenantCode is required") String tenantCode,
        @NotBlank(message = "orgName is required") String orgName,
        @NotBlank(message = "contactName is required") String contactName,
        @Email(message = "contactEmail must be valid") String contactEmail,
        @NotBlank(message = "role is required") String role
) {
}
