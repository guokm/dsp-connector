package org.tds.token;

public record TokenRewardOutcome(
        Long recordId,
        String rewardId,
        String contractId,
        long rewardAmount,
        String txHash,
        String status) {
}
