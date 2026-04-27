package org.tds.market.domain.application;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.tds.market.domain.model.MarketModels.LoginRequest;

@Component
@ConditionalOnProperty(name = "tds.market.account-access.auth-mode", havingValue = "local-session", matchIfMissing = true)
public class LocalIdentityAuthClient implements IdentityAuthClient {
    private static final DateTimeFormatter VERIFICATION_FORMAT = DateTimeFormatter.ofPattern("yyMMdd");
    private final String localPassword;

    public LocalIdentityAuthClient(@Value("${spring.security.user.password:market-dev-password}") String localPassword) {
        this.localPassword = localPassword;
    }

    @Override
    public AuthResult authenticate(LoginRequest request) {
        if (StringUtils.hasText(request.password()) && !localPassword.equals(request.password())) {
            return new AuthResult(false, request.loginName(), "", "", LocalDateTime.now(), "管理员密码不正确");
        }
        if (StringUtils.hasText(request.verificationCode())
                && !LocalDate.now().format(VERIFICATION_FORMAT).equals(request.verificationCode())) {
            return new AuthResult(false, request.loginName(), "", "", LocalDateTime.now(), "验证码不正确");
        }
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
