package org.tds.notary.audit;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

@TableName("audit_log")
public class AuditLog {
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;
    private String contractId;     // 数据合约ID
    private String transferType; // "IN" or "OUT"
    private String nodeDid;        // 通信方身份
    private String blockHash;      // 上链后的区块链凭据
    private String createTime;     // 交易记录发生的时间
    private String rawQuery;       // 溯源详细（请求向集团数仓发送的SQL或参数）

    public Long getId() { return id; }
    public String getContractId() { return contractId; }
    public String getTransferType() { return transferType; }
    public String getNodeDid() { return nodeDid; }
    public String getBlockHash() { return blockHash; }
    public String getCreateTime() { return createTime; }
    public String getRawQuery() { return rawQuery; }

    public void setId(Long id) { this.id = id; }
    public void setContractId(String contractId) { this.contractId = contractId; }
    public void setTransferType(String transferType) { this.transferType = transferType; }
    public void setNodeDid(String nodeDid) { this.nodeDid = nodeDid; }
    public void setBlockHash(String blockHash) { this.blockHash = blockHash; }
    public void setCreateTime(String createTime) { this.createTime = createTime; }
    public void setRawQuery(String rawQuery) { this.rawQuery = rawQuery; }
}
