package org.tds.enterprise.domain.contract;

import jakarta.validation.constraints.NotBlank;

public record ApprovalDecisionRequest(
        @NotBlank(message = "reviewer is required") String reviewer,
        String comment
) {
}
