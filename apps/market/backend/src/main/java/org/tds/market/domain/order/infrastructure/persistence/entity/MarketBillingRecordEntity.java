package org.tds.market.domain.order.infrastructure.persistence.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@TableName("market_billing_record")
public class MarketBillingRecordEntity {
    @TableId
    public String billingId;
    public String ledgerNo;
    public String orderId;
    public String payerSubjectType;
    public String payerOrgId;
    public String payerAccountId;
    public String payeeOrgId;
    public BigDecimal amount;
    public String currency;
    public String billingStatus;
    public String walletSettlementId;
    public String commandKey;
    public LocalDateTime createdAt;
}
