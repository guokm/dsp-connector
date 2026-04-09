package org.tds.launcher.api;

public class WalletSettlementTriggerRequest {
    private String transferId;
    private String contractId;
    private String assetId;
    private String rewardId;
    private Long rewardAmount;
    private String rewardTxHash;
    private String rewardStatus;

    public String getTransferId() { return transferId; }
    public void setTransferId(String transferId) { this.transferId = transferId; }

    public String getContractId() { return contractId; }
    public void setContractId(String contractId) { this.contractId = contractId; }

    public String getAssetId() { return assetId; }
    public void setAssetId(String assetId) { this.assetId = assetId; }

    public String getRewardId() { return rewardId; }
    public void setRewardId(String rewardId) { this.rewardId = rewardId; }

    public Long getRewardAmount() { return rewardAmount; }
    public void setRewardAmount(Long rewardAmount) { this.rewardAmount = rewardAmount; }

    public String getRewardTxHash() { return rewardTxHash; }
    public void setRewardTxHash(String rewardTxHash) { this.rewardTxHash = rewardTxHash; }

    public String getRewardStatus() { return rewardStatus; }
    public void setRewardStatus(String rewardStatus) { this.rewardStatus = rewardStatus; }
}
