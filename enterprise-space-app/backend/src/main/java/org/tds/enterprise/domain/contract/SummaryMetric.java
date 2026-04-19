package org.tds.enterprise.domain.contract;

public record SummaryMetric(
        String key,
        String label,
        String value,
        String caption
) {
}
