package org.tds.market.domain.order.infrastructure.persistence.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;

@TableName("market_delivery_record")
public class MarketDeliveryRecordEntity {
    @TableId
    public String deliveryId;
    public String deliveryNo;
    public String orderId;
    public String listingId;
    public String deliveryMode;
    public String deliveryStatus;
    public String workspaceUrl;
    public String commandKey;
    public LocalDateTime createdAt;
}
