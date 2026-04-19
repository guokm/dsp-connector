package org.tds.enterprise.domain.contract;

import jakarta.validation.constraints.NotBlank;

public record AccessRequestCreateRequest(
        @NotBlank(message = "assetName is required") String assetName,
        @NotBlank(message = "applicant is required") String applicant,
        @NotBlank(message = "applicantOrg is required") String applicantOrg,
        @NotBlank(message = "usagePurpose is required") String usagePurpose
) {
}
