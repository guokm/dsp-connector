package org.tds.enterprise.domain.contract;

import jakarta.validation.constraints.NotBlank;

public record PublishAssetRequest(
        @NotBlank(message = "assetName is required") String assetName,
        @NotBlank(message = "ownerOrg is required") String ownerOrg,
        @NotBlank(message = "ownerType is required") String ownerType,
        @NotBlank(message = "tenantCode is required") String tenantCode,
        @NotBlank(message = "deliveryMode is required") String deliveryMode,
        @NotBlank(message = "consumerScope is required") String consumerScope,
        String description
) {
}
