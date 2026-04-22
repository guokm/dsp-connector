package org.tds.enterprise.foundation.integration.wallet.persistence.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

/**
 * 钱包结算异常申诉实体。
 */
@Data
@TableName("wallet_settlement_appeal_request")
public class WalletSettlementAppealRequestEntity {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String appealRequestId;
    private String settlementRecordId;
    private String statementId;
    private String partnerOrgId;
    private String requesterUserId;
    private String requesterName;
    private String requesterType;
    private String reason;
    private String appealStatus;
    private String resolverName;
    private String appealResult;
    private String appealComment;
    private LocalDateTime resolvedAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
