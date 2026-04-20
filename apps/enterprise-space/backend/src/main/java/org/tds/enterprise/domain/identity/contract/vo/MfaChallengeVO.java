package org.tds.enterprise.domain.identity.contract.vo;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * MFA 挑战响应。
 */
@Schema(description = "MFA 挑战响应")
public record MfaChallengeVO(
        String challengeId,
        String deliveryChannel,
        String maskedTarget,
        String demoCode,
        String expireAt) {
}
