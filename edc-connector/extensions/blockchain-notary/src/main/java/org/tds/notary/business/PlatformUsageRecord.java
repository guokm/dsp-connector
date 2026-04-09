package org.tds.notary.business;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

@TableName("platform_usage_ledger")
public class PlatformUsageRecord {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String transferId;
    private String contractId;
    private String assetId;
    private String connectorId;
    private String connectorName;
    private String publisherUserId;
    private String publisherOrgId;
    private String ownerDeptId;
    private String requesterUserId;
    private String requesterOrgId;
    private String approvalTicket;
    private String usagePurpose;
    private String providerNodeDid;
    private String rewardNodeAddress;
    private String rewardNodeDid;
    private String dataHash;
    private Long dataSizeBytes;
    private String transferStatus;
    private String rewardStatus;
    private Long rewardAmount;
    private String rewardTxHash;
    private String walletUserId;
    private String walletName;
    private String walletAddress;
    private String walletDid;
    private Integer settlementRatioBps;
    private String settlementStatus;
    private Long settlementAmount;
    private String settlementTxHash;
    private String createTime;
    private String updateTime;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getTransferId() { return transferId; }
    public void setTransferId(String transferId) { this.transferId = transferId; }

    public String getContractId() { return contractId; }
    public void setContractId(String contractId) { this.contractId = contractId; }

    public String getAssetId() { return assetId; }
    public void setAssetId(String assetId) { this.assetId = assetId; }

    public String getConnectorId() { return connectorId; }
    public void setConnectorId(String connectorId) { this.connectorId = connectorId; }

    public String getConnectorName() { return connectorName; }
    public void setConnectorName(String connectorName) { this.connectorName = connectorName; }

    public String getPublisherUserId() { return publisherUserId; }
    public void setPublisherUserId(String publisherUserId) { this.publisherUserId = publisherUserId; }

    public String getPublisherOrgId() { return publisherOrgId; }
    public void setPublisherOrgId(String publisherOrgId) { this.publisherOrgId = publisherOrgId; }

    public String getOwnerDeptId() { return ownerDeptId; }
    public void setOwnerDeptId(String ownerDeptId) { this.ownerDeptId = ownerDeptId; }

    public String getRequesterUserId() { return requesterUserId; }
    public void setRequesterUserId(String requesterUserId) { this.requesterUserId = requesterUserId; }

    public String getRequesterOrgId() { return requesterOrgId; }
    public void setRequesterOrgId(String requesterOrgId) { this.requesterOrgId = requesterOrgId; }

    public String getApprovalTicket() { return approvalTicket; }
    public void setApprovalTicket(String approvalTicket) { this.approvalTicket = approvalTicket; }

    public String getUsagePurpose() { return usagePurpose; }
    public void setUsagePurpose(String usagePurpose) { this.usagePurpose = usagePurpose; }

    public String getProviderNodeDid() { return providerNodeDid; }
    public void setProviderNodeDid(String providerNodeDid) { this.providerNodeDid = providerNodeDid; }

    public String getRewardNodeAddress() { return rewardNodeAddress; }
    public void setRewardNodeAddress(String rewardNodeAddress) { this.rewardNodeAddress = rewardNodeAddress; }

    public String getRewardNodeDid() { return rewardNodeDid; }
    public void setRewardNodeDid(String rewardNodeDid) { this.rewardNodeDid = rewardNodeDid; }

    public String getDataHash() { return dataHash; }
    public void setDataHash(String dataHash) { this.dataHash = dataHash; }

    public Long getDataSizeBytes() { return dataSizeBytes; }
    public void setDataSizeBytes(Long dataSizeBytes) { this.dataSizeBytes = dataSizeBytes; }

    public String getTransferStatus() { return transferStatus; }
    public void setTransferStatus(String transferStatus) { this.transferStatus = transferStatus; }

    public String getRewardStatus() { return rewardStatus; }
    public void setRewardStatus(String rewardStatus) { this.rewardStatus = rewardStatus; }

    public Long getRewardAmount() { return rewardAmount; }
    public void setRewardAmount(Long rewardAmount) { this.rewardAmount = rewardAmount; }

    public String getRewardTxHash() { return rewardTxHash; }
    public void setRewardTxHash(String rewardTxHash) { this.rewardTxHash = rewardTxHash; }

    public String getWalletUserId() { return walletUserId; }
    public void setWalletUserId(String walletUserId) { this.walletUserId = walletUserId; }

    public String getWalletName() { return walletName; }
    public void setWalletName(String walletName) { this.walletName = walletName; }

    public String getWalletAddress() { return walletAddress; }
    public void setWalletAddress(String walletAddress) { this.walletAddress = walletAddress; }

    public String getWalletDid() { return walletDid; }
    public void setWalletDid(String walletDid) { this.walletDid = walletDid; }

    public Integer getSettlementRatioBps() { return settlementRatioBps; }
    public void setSettlementRatioBps(Integer settlementRatioBps) { this.settlementRatioBps = settlementRatioBps; }

    public String getSettlementStatus() { return settlementStatus; }
    public void setSettlementStatus(String settlementStatus) { this.settlementStatus = settlementStatus; }

    public Long getSettlementAmount() { return settlementAmount; }
    public void setSettlementAmount(Long settlementAmount) { this.settlementAmount = settlementAmount; }

    public String getSettlementTxHash() { return settlementTxHash; }
    public void setSettlementTxHash(String settlementTxHash) { this.settlementTxHash = settlementTxHash; }

    public String getCreateTime() { return createTime; }
    public void setCreateTime(String createTime) { this.createTime = createTime; }

    public String getUpdateTime() { return updateTime; }
    public void setUpdateTime(String updateTime) { this.updateTime = updateTime; }
}
