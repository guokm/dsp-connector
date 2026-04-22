package org.tds.enterprise.foundation.integration.wallet.persistence.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import lombok.Data;

/**
 * 钱包账户展示快照实体。
 */
@Data
@TableName("wallet_account_snapshot")
public class WalletAccountSnapshotEntity {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String walletUserId;
    private String ownerSubjectId;
    private String ownerType;
    private String walletStatus;
    private String currency;
    private BigDecimal availableBalance;
    private BigDecimal frozenBalance;
    private BigDecimal pendingAmount;
    private LocalDateTime lastSyncedAt;
    private String source;
    private String rawSummary;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
