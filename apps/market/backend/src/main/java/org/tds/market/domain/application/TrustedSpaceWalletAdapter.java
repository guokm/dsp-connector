package org.tds.market.domain.application;

public interface TrustedSpaceWalletAdapter extends WalletServiceClient {
    record AuthorityStatus(
            String externalId,
            String status,
            String amount,
            String currency,
            String traceId,
            String signatureVerified,
            String source) {
    }

    AuthorityStatus transactionStatus(String orderId, String transferId, String traceId);

    AuthorityStatus settlementStatus(String orderId, String settlementId, String walletId);
}
