package org.tds.enterprise.domain.contract;

import jakarta.validation.constraints.NotBlank;

public record IdentityProviderSaveRequest(
        @NotBlank(message = "providerCode is required") String providerCode,
        @NotBlank(message = "providerName is required") String providerName,
        @NotBlank(message = "protocolType is required") String protocolType,
        String tenantCode,
        String issuerUri,
        String clientId,
        String authorizePath,
        String userMappingRule,
        String status
) {
}
