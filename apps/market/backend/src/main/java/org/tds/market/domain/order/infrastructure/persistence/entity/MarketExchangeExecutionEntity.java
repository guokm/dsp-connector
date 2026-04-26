package org.tds.market.domain.order.infrastructure.persistence.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;

@TableName("market_exchange_execution")
public class MarketExchangeExecutionEntity {
    @TableId
    public String executionId;
    public String orderId;
    public String commandKey;
    public String negotiationId;
    public String contractAgreementId;
    public String transferId;
    public String providerConnectorId;
    public String consumerConnectorId;
    public String exchangeStatus;
    public String errorMessage;
    public LocalDateTime startedAt;
    public LocalDateTime completedAt;
}
