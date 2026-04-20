package org.tds.notary.audit;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

@TableName("audit_log")
public class AuditLog {
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;
    private String transferId;     // 数据面/传输过程ID
    private String contractId;     // 数据合约ID
    private String assetId;        // 资产 ID
    private String transferType; // "IN" or "OUT"
    private String nodeDid;        // 通信方身份
    private String connectorId;
    private String connectorName;
    private String publisherUserId;
    private String publisherOrgId;
    private String ownerDeptId;
    private String requesterUserId;
    private String requesterOrgId;
    private String approvalTicket;
    private String usagePurpose;
    private String blockHash;      // 上链后的区块链凭据
    private String createTime;     // 交易记录发生的时间
    private String dataHash;       // 传输载荷哈希
    private Long dataSizeBytes;    // 传输总字节数
    private String status;         // 审计状态
    private String errorDetail;    // 失败原因
    private String rewardNodeAddress;
    private String rewardNodeDid;
    private String rawQuery;       // 溯源详细（请求向集团数仓发送的SQL或参数）

    public Long getId() { return id; }
    public String getTransferId() { return transferId; }
    public String getContractId() { return contractId; }
    public String getAssetId() { return assetId; }
    public String getTransferType() { return transferType; }
    public String getNodeDid() { return nodeDid; }
    public String getConnectorId() { return connectorId; }
    public String getConnectorName() { return connectorName; }
    public String getPublisherUserId() { return publisherUserId; }
    public String getPublisherOrgId() { return publisherOrgId; }
    public String getOwnerDeptId() { return ownerDeptId; }
    public String getRequesterUserId() { return requesterUserId; }
    public String getRequesterOrgId() { return requesterOrgId; }
    public String getApprovalTicket() { return approvalTicket; }
    public String getUsagePurpose() { return usagePurpose; }
    public String getBlockHash() { return blockHash; }
    public String getCreateTime() { return createTime; }
    public String getDataHash() { return dataHash; }
    public Long getDataSizeBytes() { return dataSizeBytes; }
    public String getStatus() { return status; }
    public String getErrorDetail() { return errorDetail; }
    public String getRewardNodeAddress() { return rewardNodeAddress; }
    public String getRewardNodeDid() { return rewardNodeDid; }
    public String getRawQuery() { return rawQuery; }

    public void setId(Long id) { this.id = id; }
    public void setTransferId(String transferId) { this.transferId = transferId; }
    public void setContractId(String contractId) { this.contractId = contractId; }
    public void setAssetId(String assetId) { this.assetId = assetId; }
    public void setTransferType(String transferType) { this.transferType = transferType; }
    public void setNodeDid(String nodeDid) { this.nodeDid = nodeDid; }
    public void setConnectorId(String connectorId) { this.connectorId = connectorId; }
    public void setConnectorName(String connectorName) { this.connectorName = connectorName; }
    public void setPublisherUserId(String publisherUserId) { this.publisherUserId = publisherUserId; }
    public void setPublisherOrgId(String publisherOrgId) { this.publisherOrgId = publisherOrgId; }
    public void setOwnerDeptId(String ownerDeptId) { this.ownerDeptId = ownerDeptId; }
    public void setRequesterUserId(String requesterUserId) { this.requesterUserId = requesterUserId; }
    public void setRequesterOrgId(String requesterOrgId) { this.requesterOrgId = requesterOrgId; }
    public void setApprovalTicket(String approvalTicket) { this.approvalTicket = approvalTicket; }
    public void setUsagePurpose(String usagePurpose) { this.usagePurpose = usagePurpose; }
    public void setBlockHash(String blockHash) { this.blockHash = blockHash; }
    public void setCreateTime(String createTime) { this.createTime = createTime; }
    public void setDataHash(String dataHash) { this.dataHash = dataHash; }
    public void setDataSizeBytes(Long dataSizeBytes) { this.dataSizeBytes = dataSizeBytes; }
    public void setStatus(String status) { this.status = status; }
    public void setErrorDetail(String errorDetail) { this.errorDetail = errorDetail; }
    public void setRewardNodeAddress(String rewardNodeAddress) { this.rewardNodeAddress = rewardNodeAddress; }
    public void setRewardNodeDid(String rewardNodeDid) { this.rewardNodeDid = rewardNodeDid; }
    public void setRawQuery(String rawQuery) { this.rawQuery = rawQuery; }
}
