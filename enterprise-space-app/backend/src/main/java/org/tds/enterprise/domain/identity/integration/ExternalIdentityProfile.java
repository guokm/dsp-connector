package org.tds.enterprise.domain.identity.integration;

/**
 * 外部身份源返回的用户画像。
 */
public record ExternalIdentityProfile(
        String externalUserCode,
        String displayName,
        String email,
        String rawProfile) {
}
