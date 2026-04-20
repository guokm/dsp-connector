package org.tds.enterprise.foundation.integration.service;

/**
 * 伙伴钱包同步结果。
 */
public record PartnerWalletSyncResult(
        String walletUserId,
        String walletStatus,
        Integer settlementRatioBps,
        String errorMessage) {

    public boolean success() {
        return errorMessage == null || errorMessage.isBlank();
    }
}
