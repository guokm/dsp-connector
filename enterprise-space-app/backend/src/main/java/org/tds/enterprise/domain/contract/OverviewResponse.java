package org.tds.enterprise.domain.contract;

import java.util.List;

public record OverviewResponse(
        List<SummaryMetric> metrics,
        List<String> identityModes,
        List<String> portalScopes,
        List<CapabilityGap> gaps
) {
}
