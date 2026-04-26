package org.tds.market.domain.application;

import java.time.LocalDateTime;
import org.tds.market.domain.model.MarketModels.LoginRequest;

public interface IdentityAuthClient {
    AuthResult authenticate(LoginRequest request);

    AuthResult refresh(String token);

    String mode();

    record AuthResult(
            boolean authenticated,
            String loginName,
            String externalAccountId,
            String accessToken,
            LocalDateTime expiresAt,
            String reason) {
    }
}
