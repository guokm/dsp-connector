package org.tds.market.domain.application;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;
import org.tds.market.app.config.MarketIntegrationProperties;
import org.tds.market.domain.model.MarketModels.WalletProjection;

@Component
@ConditionalOnProperty(name = "tds.market.trusted-space.mode", havingValue = "real")
public class HttpTrustedSpaceWalletAdapter implements TrustedSpaceWalletAdapter {
    private final RestClient restClient = RestClient.create();
    private final MarketIntegrationProperties properties;

    public HttpTrustedSpaceWalletAdapter(MarketIntegrationProperties properties) {
        this.properties = properties;
    }

    @Override
    public List<WalletProjection> walletProjections() {
        var trustedSpace = properties.getTrustedSpace();
        var url = MarketHttpSupport.absoluteUrl(trustedSpace.getBaseUrl(), trustedSpace.getWalletQueryPath());
        var uri = MarketHttpSupport.uriWithQuery(url, Map.of("offset", "0", "limit", "200"));
        var response = MarketHttpSupport.getForMap(restClient, uri.toString(), trustedSpace.getAuthHeader(), trustedSpace.getAuthToken());
        return MarketHttpSupport.items(response).stream()
                .filter(item -> StringUtils.hasText(MarketHttpSupport.text(item, "walletUserId", "publisherUserId", "walletId")))
                .map(this::toProjection)
                .toList();
    }

    @Override
    public AuthorityStatus transactionStatus(String orderId, String transferId, String traceId) {
        var trustedSpace = properties.getTrustedSpace();
        var url = MarketHttpSupport.absoluteUrl(trustedSpace.getBaseUrl(), trustedSpace.getTransactionQueryPath());
        var uri = MarketHttpSupport.uriWithQuery(url, Map.of(
                "orderId", firstText(orderId, ""),
                "transferId", firstText(transferId, ""),
                "traceId", firstText(traceId, "")));
        var response = MarketHttpSupport.getForMap(restClient, uri.toString(), trustedSpace.getAuthHeader(), trustedSpace.getAuthToken());
        return toAuthorityStatus(response, "transactionId", "transactionStatus", "trusted-space-base-transaction-status-api");
    }

    @Override
    public AuthorityStatus settlementStatus(String orderId, String settlementId, String walletId) {
        var trustedSpace = properties.getTrustedSpace();
        var url = MarketHttpSupport.absoluteUrl(trustedSpace.getBaseUrl(), trustedSpace.getSettlementQueryPath());
        var uri = MarketHttpSupport.uriWithQuery(url, Map.of(
                "orderId", firstText(orderId, ""),
                "settlementId", firstText(settlementId, ""),
                "walletId", firstText(walletId, "")));
        var response = MarketHttpSupport.getForMap(restClient, uri.toString(), trustedSpace.getAuthHeader(), trustedSpace.getAuthToken());
        return toAuthorityStatus(response, "settlementId", "settlementStatus", "trusted-space-base-settlement-status-api");
    }

    private WalletProjection toProjection(Map<String, Object> item) {
        var walletUserId = firstText(MarketHttpSupport.text(item, "walletUserId"),
                MarketHttpSupport.text(item, "publisherUserId", "publisherOrgId"));
        var subjectId = firstText(MarketHttpSupport.text(item, "publisherOrgId"), walletUserId);
        var updatedAt = firstDateTime(item, "updateTime", "updatedAt", "createTime", "createdAt");
        return new WalletProjection(
                "wallet-projection-" + walletUserId,
                subjectId.startsWith("org-") ? "ORGANIZATION" : "ACCOUNT",
                subjectId,
                firstText(MarketHttpSupport.text(item, "walletId", "walletDid", "walletAddress"), walletUserId),
                firstText(MarketHttpSupport.text(item, "status"), "ACTIVE"),
                firstText(MarketHttpSupport.text(item, "balance", "walletBalance", "chainBalance"), "0"),
                firstText(MarketHttpSupport.text(item, "currency"), "CNY"),
                firstText(MarketHttpSupport.text(item, "settlementStatus"), "AUTHORITATIVE"),
                "trusted-space-base-wallet-status-api",
                updatedAt == null ? LocalDateTime.now() : updatedAt);
    }

    private AuthorityStatus toAuthorityStatus(Map<String, Object> source, String idKey, String statusKey, String fallbackSource) {
        return new AuthorityStatus(
                firstText(MarketHttpSupport.text(source, idKey, "externalId", "id"), ""),
                firstText(MarketHttpSupport.text(source, statusKey, "status"), "UNKNOWN"),
                firstText(MarketHttpSupport.text(source, "amount", "balance"), ""),
                firstText(MarketHttpSupport.text(source, "currency"), ""),
                firstText(MarketHttpSupport.text(source, "traceId", "requestId"), ""),
                normalizeSignature(MarketHttpSupport.text(source, "signatureVerified", "verified", "signatureStatus")),
                firstText(MarketHttpSupport.text(source, "source", "projectionSource"), fallbackSource));
    }

    private String normalizeSignature(String value) {
        if ("true".equalsIgnoreCase(value) || "VERIFIED".equalsIgnoreCase(value) || "VALID".equalsIgnoreCase(value)) {
            return "VERIFIED";
        }
        if ("false".equalsIgnoreCase(value) || "FAILED".equalsIgnoreCase(value) || "INVALID".equalsIgnoreCase(value)) {
            return "FAILED";
        }
        return StringUtils.hasText(value) ? value : "UNVERIFIED";
    }

    private LocalDateTime firstDateTime(Map<String, Object> source, String... keys) {
        for (String key : keys) {
            var value = MarketHttpSupport.dateTime(source, key);
            if (value != null) {
                return value;
            }
        }
        return null;
    }

    private String firstText(String first, String second) {
        return StringUtils.hasText(first) ? first : second;
    }
}
