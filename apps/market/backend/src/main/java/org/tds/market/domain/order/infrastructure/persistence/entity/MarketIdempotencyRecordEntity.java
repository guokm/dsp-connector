package org.tds.market.domain.order.infrastructure.persistence.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;

@TableName("market_idempotency_record")
public class MarketIdempotencyRecordEntity {
    @TableId
    public String idempotencyKey;
    public String businessType;
    public String businessId;
    public String payloadHash;
    public String resultJson;
    public String status;
    public LocalDateTime createdAt;
    public LocalDateTime updatedAt;
}
