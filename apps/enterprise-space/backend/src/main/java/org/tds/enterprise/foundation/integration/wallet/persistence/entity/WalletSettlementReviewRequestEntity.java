package org.tds.enterprise.foundation.integration.wallet.persistence.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

/**
 * 钱包结算复核申请实体。
 */
@Data
@TableName("wallet_settlement_review_request")
public class WalletSettlementReviewRequestEntity {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String reviewRequestId;
    private String settlementRecordId;
    private String partnerOrgId;
    private String requesterUserId;
    private String requesterName;
    private String requesterType;
    private String reason;
    private String reviewStatus;
    private String reviewerName;
    private String reviewResult;
    private String reviewComment;
    private LocalDateTime resolvedAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
