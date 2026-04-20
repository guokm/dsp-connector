package org.tds.walletservice.api;

public class WalletSettlementOutcome {
    private boolean recorded;
    private String message;
    private Long id;
    private String settlementId;
    private String transferId;
    private String contractId;
    private String assetId;
    private String connectorId;
    private String connectorName;
    private String providerNodeDid;
    private String publisherUserId;
    private String publisherOrgId;
    private String ownerDeptId;
    private String requesterUserId;
    private String requesterOrgId;
    private String walletUserId;
    private String walletName;
    private String walletAddress;
    private String walletDid;
    private String sourceRewardId;
    private Long sourceRewardAmount;
    private Integer settlementRatioBps;
    private Long settlementAmount;
    private String status;
    private String txHash;
    private String createTime;
    private String updateTime;

    public boolean isRecorded() {
        return recorded;
    }

    public void setRecorded(boolean recorded) {
        this.recorded = recorded;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getSettlementId() {
        return settlementId;
    }

    public void setSettlementId(String settlementId) {
        this.settlementId = settlementId;
    }

    public String getTransferId() {
        return transferId;
    }

    public void setTransferId(String transferId) {
        this.transferId = transferId;
    }

    public String getContractId() {
        return contractId;
    }

    public void setContractId(String contractId) {
        this.contractId = contractId;
    }

    public String getAssetId() {
        return assetId;
    }

    public void setAssetId(String assetId) {
        this.assetId = assetId;
    }

    public String getConnectorId() {
        return connectorId;
    }

    public void setConnectorId(String connectorId) {
        this.connectorId = connectorId;
    }

    public String getConnectorName() {
        return connectorName;
    }

    public void setConnectorName(String connectorName) {
        this.connectorName = connectorName;
    }

    public String getProviderNodeDid() {
        return providerNodeDid;
    }

    public void setProviderNodeDid(String providerNodeDid) {
        this.providerNodeDid = providerNodeDid;
    }

    public String getPublisherUserId() {
        return publisherUserId;
    }

    public void setPublisherUserId(String publisherUserId) {
        this.publisherUserId = publisherUserId;
    }

    public String getPublisherOrgId() {
        return publisherOrgId;
    }

    public void setPublisherOrgId(String publisherOrgId) {
        this.publisherOrgId = publisherOrgId;
    }

    public String getOwnerDeptId() {
        return ownerDeptId;
    }

    public void setOwnerDeptId(String ownerDeptId) {
        this.ownerDeptId = ownerDeptId;
    }

    public String getRequesterUserId() {
        return requesterUserId;
    }

    public void setRequesterUserId(String requesterUserId) {
        this.requesterUserId = requesterUserId;
    }

    public String getRequesterOrgId() {
        return requesterOrgId;
    }

    public void setRequesterOrgId(String requesterOrgId) {
        this.requesterOrgId = requesterOrgId;
    }

    public String getWalletUserId() {
        return walletUserId;
    }

    public void setWalletUserId(String walletUserId) {
        this.walletUserId = walletUserId;
    }

    public String getWalletName() {
        return walletName;
    }

    public void setWalletName(String walletName) {
        this.walletName = walletName;
    }

    public String getWalletAddress() {
        return walletAddress;
    }

    public void setWalletAddress(String walletAddress) {
        this.walletAddress = walletAddress;
    }

    public String getWalletDid() {
        return walletDid;
    }

    public void setWalletDid(String walletDid) {
        this.walletDid = walletDid;
    }

    public String getSourceRewardId() {
        return sourceRewardId;
    }

    public void setSourceRewardId(String sourceRewardId) {
        this.sourceRewardId = sourceRewardId;
    }

    public Long getSourceRewardAmount() {
        return sourceRewardAmount;
    }

    public void setSourceRewardAmount(Long sourceRewardAmount) {
        this.sourceRewardAmount = sourceRewardAmount;
    }

    public Integer getSettlementRatioBps() {
        return settlementRatioBps;
    }

    public void setSettlementRatioBps(Integer settlementRatioBps) {
        this.settlementRatioBps = settlementRatioBps;
    }

    public Long getSettlementAmount() {
        return settlementAmount;
    }

    public void setSettlementAmount(Long settlementAmount) {
        this.settlementAmount = settlementAmount;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getTxHash() {
        return txHash;
    }

    public void setTxHash(String txHash) {
        this.txHash = txHash;
    }

    public String getCreateTime() {
        return createTime;
    }

    public void setCreateTime(String createTime) {
        this.createTime = createTime;
    }

    public String getUpdateTime() {
        return updateTime;
    }

    public void setUpdateTime(String updateTime) {
        this.updateTime = updateTime;
    }
}
