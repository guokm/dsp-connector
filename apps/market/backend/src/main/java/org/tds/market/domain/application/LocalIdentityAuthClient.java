package org.tds.market.domain.application;

import java.time.LocalDateTime;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.tds.market.domain.model.MarketModels.LoginRequest;

@Component
@ConditionalOnProperty(name = "tds.market.account-access.auth-mode", havingValue = "local-session", matchIfMissing = true)
public class LocalIdentityAuthClient implements IdentityAuthClient {
    @Override
    public AuthResult authenticate(LoginRequest request) {
        return new AuthResult(true, request.loginName(), "", "", LocalDateTime.now().plusDays(7), "local-session");
    }

    @Override
    public AuthResult refresh(String token) {
        return new AuthResult(true, "", "", "", LocalDateTime.now().plusDays(7), "local-session-refresh");
    }

    @Override
    public String mode() {
        return "local-session";
    }
}
