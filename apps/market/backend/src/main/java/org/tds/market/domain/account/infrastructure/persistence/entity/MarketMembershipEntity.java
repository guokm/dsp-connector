package org.tds.market.domain.account.infrastructure.persistence.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;

@TableName("market_membership")
public class MarketMembershipEntity {
    @TableId(type = IdType.AUTO)
    public Long membershipId;
    public String accountId;
    public String orgId;
    public String memberType;
    public String source;
    public String status;
    public String sourceEventId;
    public LocalDateTime joinedAt;
}
