package org.tds.enterprise.foundation.integration.wallet.persistence.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import lombok.Data;

/**
 * 钱包结算规则实体。
 */
@Data
@TableName("wallet_settlement_rule")
public class WalletSettlementRuleEntity {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String ruleId;
    private String partnerOrgId;
    private String subjectType;
    private String currency;
    private String billCycle;
    private Integer settlementRatioBps;
    private BigDecimal minSettlementAmount;
    private Boolean autoReconcileFlag;
    private Boolean multiCurrencyFlag;
    private String status;
    private String effectiveFrom;
    private String effectiveTo;
    private String updatedBy;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
