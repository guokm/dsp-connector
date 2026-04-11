package org.tds.token;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

/**
 * Token 激励台账记录 —— 对应 MySQL 表 {@code token_ledger}
 * <p>
 * 每完成一次数据传输，生成一条激励记录：
 * <ul>
 *   <li>谁获奖（nodeAddress、nodeDid）</li>
 *   <li>奖励多少（rewardAmount，单位 TDST，不含 decimals）</li>
 *   <li>数据体量（dataSizeBytes，用于按流量计费计算）</li>
 *   <li>链上交易（txHash，异步填充，失败时为 CHAIN_ERROR）</li>
 *   <li>对应的 EDC 合约协议（contractId）</li>
 * </ul>
 */
@TableName("token_ledger")
public class TokenLedgerRecord {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 奖励幂等键 */
    private String rewardId;

    /** EDC Contract Agreement ID */
    private String contractId;

    /** 奖励节点的链上地址（0x...） */
    private String nodeAddress;

    /** 奖励节点的 DID（did:tds:...） */
    private String nodeDid;

    /** 奖励 TDST 数量（整数，不含 decimals 精度）*/
    private Long rewardAmount;

    /** 传输数据总字节数（来自 AuditedWarehouseInputStream 统计） */
    private Long dataSizeBytes;

    /** 链上交易 Hash，写链成功后填充，失败时写 "CHAIN_ERROR:{reason}" */
    private String txHash;

    /** 记录创建时间（ISO-8601） */
    private String createTime;

    /** 奖励状态: PENDING / CONFIRMED / LOCAL_RECORDED / FAILED */
    private String status;

    // ----- getters/setters -----

    public Long getId()                       { return id; }
    public void setId(Long id)               { this.id = id; }

    public String getRewardId()               { return rewardId; }
    public void setRewardId(String v)         { this.rewardId = v; }

    public String getContractId()             { return contractId; }
    public void setContractId(String v)       { this.contractId = v; }

    public String getNodeAddress()            { return nodeAddress; }
    public void setNodeAddress(String v)      { this.nodeAddress = v; }

    public String getNodeDid()                { return nodeDid; }
    public void setNodeDid(String v)          { this.nodeDid = v; }

    public Long getRewardAmount()             { return rewardAmount; }
    public void setRewardAmount(Long v)       { this.rewardAmount = v; }

    public Long getDataSizeBytes()            { return dataSizeBytes; }
    public void setDataSizeBytes(Long v)      { this.dataSizeBytes = v; }

    public String getTxHash()                 { return txHash; }
    public void setTxHash(String v)           { this.txHash = v; }

    public String getCreateTime()             { return createTime; }
    public void setCreateTime(String v)       { this.createTime = v; }

    public String getStatus()                 { return status; }
    public void setStatus(String v)           { this.status = v; }
}
