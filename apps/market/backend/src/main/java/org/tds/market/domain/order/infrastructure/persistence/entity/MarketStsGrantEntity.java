package org.tds.market.domain.order.infrastructure.persistence.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;

@TableName("market_sts_grant")
public class MarketStsGrantEntity {
    @TableId
    public String grantId;
    public String externalGrantId;
    public String subjectAccountId;
    public String subjectOrgId;
    public String connectorId;
    public String assetId;
    public String listingId;
    public String orderId;
    public String audience;
    public String scope;
    public String tokenFingerprint;
    public String commandKey;
    public String status;
    public LocalDateTime issuedAt;
    public LocalDateTime expiresAt;
}
