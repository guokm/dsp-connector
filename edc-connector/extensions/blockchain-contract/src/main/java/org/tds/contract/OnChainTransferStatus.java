package org.tds.contract;

public record OnChainTransferStatus(
        String contractId,
        String providerDid,
        String consumerDid,
        String dataHash,
        int status,
        long initiatedAt,
        long completedAt,
        long updatedAt,
        String failureReason) {

    public String statusLabel() {
        return switch (status) {
            case 1 -> "INITIATED";
            case 2 -> "COMPLETED";
            case 3 -> "FAILED";
            default -> "NONE";
        };
    }
}
