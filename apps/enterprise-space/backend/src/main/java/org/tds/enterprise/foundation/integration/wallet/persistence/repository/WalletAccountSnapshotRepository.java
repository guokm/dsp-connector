package org.tds.enterprise.foundation.integration.wallet.persistence.repository;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Optional;
import org.springframework.stereotype.Repository;
import org.springframework.util.StringUtils;
import org.tds.enterprise.foundation.integration.wallet.contract.vo.WalletAccountSnapshotVO;
import org.tds.enterprise.foundation.integration.wallet.persistence.entity.WalletAccountSnapshotEntity;
import org.tds.enterprise.foundation.integration.wallet.persistence.mapper.WalletAccountSnapshotMapper;

/**
 * 钱包账户展示快照仓储。
 */
@Repository
public class WalletAccountSnapshotRepository {
    private static final DateTimeFormatter DISPLAY_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final WalletAccountSnapshotMapper mapper;

    public WalletAccountSnapshotRepository(WalletAccountSnapshotMapper mapper) {
        this.mapper = mapper;
    }

    public WalletAccountSnapshotVO upsert(
            String walletUserId,
            String ownerSubjectId,
            String ownerType,
            String walletStatus,
            String currency,
            BigDecimal availableBalance,
            BigDecimal frozenBalance,
            BigDecimal pendingAmount,
            String source,
            String rawSummary) {
        if (!StringUtils.hasText(walletUserId)) {
            return null;
        }
        var entity = mapper.selectOne(Wrappers.<WalletAccountSnapshotEntity>lambdaQuery()
                .eq(WalletAccountSnapshotEntity::getWalletUserId, walletUserId)
                .last("limit 1"));
        var now = LocalDateTime.now();
        if (entity == null) {
            entity = new WalletAccountSnapshotEntity();
            entity.setWalletUserId(walletUserId);
            entity.setCreatedAt(now);
        }
        entity.setOwnerSubjectId(ownerSubjectId);
        entity.setOwnerType(ownerType);
        entity.setWalletStatus(StringUtils.hasText(walletStatus) ? walletStatus : "UNKNOWN");
        entity.setCurrency(StringUtils.hasText(currency) ? currency : "POINT");
        entity.setAvailableBalance(availableBalance);
        entity.setFrozenBalance(frozenBalance);
        entity.setPendingAmount(pendingAmount);
        entity.setLastSyncedAt(now);
        entity.setSource(StringUtils.hasText(source) ? source : "LOCAL_LEDGER");
        entity.setRawSummary(rawSummary);
        entity.setUpdatedAt(now);
        if (entity.getId() == null) {
            mapper.insert(entity);
        } else {
            mapper.updateById(entity);
        }
        return toVO(entity);
    }

    public Optional<WalletAccountSnapshotVO> findByWalletUserId(String walletUserId) {
        if (!StringUtils.hasText(walletUserId)) {
            return Optional.empty();
        }
        return Optional.ofNullable(mapper.selectOne(Wrappers.<WalletAccountSnapshotEntity>lambdaQuery()
                        .eq(WalletAccountSnapshotEntity::getWalletUserId, walletUserId)
                        .last("limit 1")))
                .map(this::toVO);
    }

    private WalletAccountSnapshotVO toVO(WalletAccountSnapshotEntity entity) {
        return new WalletAccountSnapshotVO(
                entity.getWalletUserId(),
                entity.getOwnerSubjectId(),
                entity.getOwnerType(),
                entity.getWalletStatus(),
                entity.getCurrency(),
                entity.getAvailableBalance(),
                entity.getFrozenBalance(),
                entity.getPendingAmount(),
                entity.getLastSyncedAt() == null ? "-" : entity.getLastSyncedAt().format(DISPLAY_TIME_FORMATTER),
                entity.getSource(),
                entity.getRawSummary());
    }
}
