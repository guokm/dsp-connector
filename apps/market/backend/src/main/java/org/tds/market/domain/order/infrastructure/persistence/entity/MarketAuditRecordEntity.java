package org.tds.market.domain.order.infrastructure.persistence.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;

@TableName("market_audit_record")
public class MarketAuditRecordEntity {
    @TableId
    public String auditId;
    public String requestId;
    public String accountId;
    public String orgId;
    public String operationType;
    public String businessType;
    public String businessId;
    public String result;
    public String detail;
    public LocalDateTime createdAt;
}
