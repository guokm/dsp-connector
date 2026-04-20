package org.tds.enterprise.foundation.integration.wallet.persistence.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import lombok.Data;

/**
 * 钱包结算台账实体。
 */
@Data
@TableName("wallet_settlement_record")
public class WalletSettlementRecordEntity {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String settlementRecordId;
    private String businessType;
    private String businessId;
    private String partnerOrgId;
    private String walletUserId;
    private String settlementId;
    private String settlementStatus;
    private String rewardStatus;
    private BigDecimal amount;
    private String currency;
    private String billPeriod;
    private String reconciliationStatus;
    private String reconciliationMessage;
    private LocalDateTime reconciledAt;
    private String errorMessage;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
