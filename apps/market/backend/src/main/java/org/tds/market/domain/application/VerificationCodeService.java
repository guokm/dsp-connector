package org.tds.market.domain.application;

public interface VerificationCodeService {
    boolean verify(String phone, String loginName, String code);

    String mode();
}
