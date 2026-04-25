package org.tds.market.domain.application;

import java.util.Map;

public interface EnterpriseAssetDetailClient {
    DetailFetchResult fetch(DetailFetchCommand command);

    record DetailFetchCommand(
            String listingId,
            String detailUrl,
            String detailApi,
            Map<String, Object> fallbackPayload) {
    }

    record DetailFetchResult(
            String status,
            Map<String, Object> payload,
            String errorMessage) {
    }
}
