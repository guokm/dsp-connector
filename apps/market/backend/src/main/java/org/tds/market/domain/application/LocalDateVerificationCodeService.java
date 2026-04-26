package org.tds.market.domain.application;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "tds.market.account-access.verification-mode", havingValue = "local-date", matchIfMissing = true)
public class LocalDateVerificationCodeService implements VerificationCodeService {
    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyMMdd");

    @Override
    public boolean verify(String phone, String loginName, String code) {
        return LocalDate.now().format(FORMATTER).equals(code);
    }

    @Override
    public String mode() {
        return "local-date";
    }
}
