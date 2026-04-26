package org.tds.market.domain.application;

import java.time.LocalDateTime;
import java.util.UUID;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.tds.market.domain.model.MarketModels.IssueStsRequest;

@Component
@ConditionalOnProperty(name = "tds.market.trusted-space.mode", havingValue = "mock", matchIfMissing = true)
public class LocalTrustedSpaceExchangeAdapter implements TrustedSpaceExchangeAdapter {
    @Override
    public StsTokenIssue issueStsToken(IssueStsRequest request) {
        var issuedAt = LocalDateTime.now();
        var grantId = "sts-" + shortId();
        return new StsTokenIssue(
                grantId,
                UUID.randomUUID().toString().replace("-", "").substring(0, 12),
                "ACTIVE",
                issuedAt,
                issuedAt.plusMinutes(30),
                "local trusted-space mock issued grant " + grantId);
    }

    @Override
    public DataExchangeStart startDataExchange(DataExchangeCommand command) {
        var startedAt = LocalDateTime.now();
        var transferId = "transfer-" + shortId();
        return new DataExchangeStart(
                "exec-" + shortId(),
                "neg-" + shortId(),
                "contract-" + shortId(),
                transferId,
                "COMPLETED",
                null,
                startedAt,
                startedAt.plusSeconds(18),
                "local trusted-space mock completed transfer " + transferId);
    }

    private String shortId() {
        return UUID.randomUUID().toString().substring(0, 8);
    }
}
