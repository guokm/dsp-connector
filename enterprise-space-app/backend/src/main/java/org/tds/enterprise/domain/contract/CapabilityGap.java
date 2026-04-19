package org.tds.enterprise.domain.contract;

public record CapabilityGap(
        String capability,
        String layer,
        String currentStatus,
        String recommendedAction
) {
}
