package org.tds.enterprise.foundation.integration.wallet.persistence.repository;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.UUID;
import org.springframework.stereotype.Repository;
import org.springframework.util.StringUtils;
import org.tds.enterprise.foundation.api.PageResult;
import org.tds.enterprise.foundation.contract.dto.PageQueryDTO;
import org.tds.enterprise.foundation.integration.wallet.contract.vo.WalletSettlementRecordVO;
import org.tds.enterprise.foundation.integration.wallet.persistence.entity.WalletSettlementRecordEntity;
import org.tds.enterprise.foundation.integration.wallet.persistence.mapper.WalletSettlementRecordMapper;

/**
 * 钱包结算台账仓储。
 */
@Repository
public class WalletSettlementRepository {
    private static final DateTimeFormatter DISPLAY_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final WalletSettlementRecordMapper walletSettlementRecordMapper;

    public WalletSettlementRepository(WalletSettlementRecordMapper walletSettlementRecordMapper) {
        this.walletSettlementRecordMapper = walletSettlementRecordMapper;
    }

    public WalletSettlementRecordVO saveOrUpdate(
            String businessType,
            String businessId,
            String partnerOrgId,
            String walletUserId,
            String settlementId,
            String settlementStatus,
            String rewardStatus,
            Long amount,
            String currency,
            String errorMessage) {
        var entity = walletSettlementRecordMapper.selectOne(Wrappers.<WalletSettlementRecordEntity>lambdaQuery()
                .eq(WalletSettlementRecordEntity::getBusinessType, businessType)
                .eq(WalletSettlementRecordEntity::getBusinessId, businessId)
                .orderByDesc(WalletSettlementRecordEntity::getUpdatedAt)
                .last("limit 1"));
        if (entity == null) {
            entity = new WalletSettlementRecordEntity();
            entity.setSettlementRecordId("settle-" + UUID.randomUUID().toString().substring(0, 8));
            entity.setBusinessType(businessType);
            entity.setBusinessId(businessId);
            entity.setCreatedAt(LocalDateTime.now());
        }
        entity.setPartnerOrgId(defaultValue(partnerOrgId, "-"));
        entity.setWalletUserId(walletUserId);
        entity.setSettlementId(settlementId);
        entity.setSettlementStatus(defaultValue(settlementStatus, "PENDING"));
        entity.setRewardStatus(rewardStatus);
        entity.setAmount(amount == null ? null : BigDecimal.valueOf(amount));
        entity.setCurrency(defaultValue(currency, "POINT"));
        entity.setErrorMessage(errorMessage);
        entity.setUpdatedAt(LocalDateTime.now());
        if (entity.getId() == null) {
            walletSettlementRecordMapper.insert(entity);
        } else {
            walletSettlementRecordMapper.updateById(entity);
        }
        return toVO(entity);
    }

    public PageResult<WalletSettlementRecordVO> page(PageQueryDTO queryDTO) {
        var pageNo = queryDTO == null || queryDTO.pageNo() == null || queryDTO.pageNo() <= 0 ? 1 : queryDTO.pageNo();
        var pageSize = queryDTO == null || queryDTO.pageSize() == null || queryDTO.pageSize() <= 0 ? 10 : queryDTO.pageSize();
        var page = new Page<WalletSettlementRecordEntity>(pageNo, pageSize);
        var result = walletSettlementRecordMapper.selectPage(page, Wrappers.<WalletSettlementRecordEntity>lambdaQuery()
                .and(queryDTO != null && StringUtils.hasText(queryDTO.keyword()), wrapper -> wrapper
                        .like(WalletSettlementRecordEntity::getBusinessId, queryDTO.keyword())
                        .or()
                        .like(WalletSettlementRecordEntity::getSettlementId, queryDTO.keyword())
                        .or()
                        .like(WalletSettlementRecordEntity::getPartnerOrgId, queryDTO.keyword()))
                .eq(queryDTO != null && StringUtils.hasText(queryDTO.status()), WalletSettlementRecordEntity::getSettlementStatus, queryDTO.status())
                .orderByDesc(WalletSettlementRecordEntity::getUpdatedAt));
        return PageResult.of(result.getRecords().stream().map(this::toVO).toList(), result.getTotal(), pageNo, pageSize);
    }

    private WalletSettlementRecordVO toVO(WalletSettlementRecordEntity entity) {
        return new WalletSettlementRecordVO(
                entity.getSettlementRecordId(),
                entity.getBusinessType(),
                entity.getBusinessId(),
                entity.getPartnerOrgId(),
                entity.getWalletUserId(),
                entity.getSettlementId(),
                entity.getSettlementStatus(),
                entity.getRewardStatus(),
                entity.getAmount(),
                entity.getCurrency(),
                entity.getErrorMessage(),
                entity.getUpdatedAt() == null ? "-" : entity.getUpdatedAt().format(DISPLAY_TIME_FORMATTER));
    }

    private String defaultValue(String value, String defaultValue) {
        return StringUtils.hasText(value) ? value : defaultValue;
    }
}
