package org.tds.enterprise.foundation.integration.wallet.persistence.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import lombok.Data;

/**
 * 钱包账单实体。
 */
@Data
@TableName("wallet_billing_statement")
public class WalletBillingStatementEntity {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String statementId;
    private String statementNo;
    private String partnerOrgId;
    private String walletUserId;
    private String subjectType;
    private String billPeriod;
    private String billCycle;
    private String currency;
    private Integer recordCount;
    private BigDecimal totalAmount;
    private BigDecimal settledAmount;
    private BigDecimal pendingAmount;
    private BigDecimal exceptionAmount;
    private String statementStatus;
    private String generatedBy;
    private LocalDateTime generatedAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
