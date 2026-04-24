package org.tds.market.domain.application;

import java.time.LocalDateTime;
import org.tds.market.domain.model.MarketModels.IssueStsRequest;

public interface TrustedSpaceExchangeAdapter {
    StsTokenIssue issueStsToken(IssueStsRequest request);

    DataExchangeStart startDataExchange(DataExchangeCommand command);

    record StsTokenIssue(
            String grantId,
            String tokenFingerprint,
            String status,
            LocalDateTime issuedAt,
            LocalDateTime expiresAt,
            String responseSummary) {
    }

    record DataExchangeCommand(
            String orderId,
            String listingId,
            String assetId,
            String providerConnectorId,
            String consumerConnectorId,
            String stsGrantId,
            String commandKey) {
    }

    record DataExchangeStart(
            String executionId,
            String negotiationId,
            String contractAgreementId,
            String transferId,
            String exchangeStatus,
            String errorMessage,
            LocalDateTime startedAt,
            LocalDateTime completedAt,
            String responseSummary) {
    }
}
