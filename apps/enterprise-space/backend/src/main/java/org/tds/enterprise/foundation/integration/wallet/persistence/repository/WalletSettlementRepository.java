package org.tds.enterprise.foundation.integration.wallet.persistence.repository;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Repository;
import org.springframework.util.StringUtils;
import org.tds.enterprise.foundation.api.PageResult;
import org.tds.enterprise.foundation.contract.dto.PageQueryDTO;
import org.tds.enterprise.foundation.integration.wallet.contract.vo.WalletSettlementRecordVO;
import org.tds.enterprise.foundation.integration.wallet.contract.vo.WalletSettlementSummaryVO;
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
        entity.setBillPeriod(LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMM")));
        entity.setReconciliationStatus(defaultValue(entity.getReconciliationStatus(), "PENDING"));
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

    public PageResult<WalletSettlementRecordVO> pageByPartnerOrgId(String partnerOrgId, PageQueryDTO queryDTO) {
        var pageNo = queryDTO == null || queryDTO.pageNo() == null || queryDTO.pageNo() <= 0 ? 1 : queryDTO.pageNo();
        var pageSize = queryDTO == null || queryDTO.pageSize() == null || queryDTO.pageSize() <= 0 ? 10 : queryDTO.pageSize();
        var page = new Page<WalletSettlementRecordEntity>(pageNo, pageSize);
        var result = walletSettlementRecordMapper.selectPage(page, Wrappers.<WalletSettlementRecordEntity>lambdaQuery()
                .eq(WalletSettlementRecordEntity::getPartnerOrgId, partnerOrgId)
                .and(queryDTO != null && StringUtils.hasText(queryDTO.keyword()), wrapper -> wrapper
                        .like(WalletSettlementRecordEntity::getBusinessId, queryDTO.keyword())
                        .or()
                        .like(WalletSettlementRecordEntity::getSettlementId, queryDTO.keyword()))
                .eq(queryDTO != null && StringUtils.hasText(queryDTO.status()), WalletSettlementRecordEntity::getSettlementStatus, queryDTO.status())
                .orderByDesc(WalletSettlementRecordEntity::getUpdatedAt));
        return PageResult.of(result.getRecords().stream().map(this::toVO).toList(), result.getTotal(), pageNo, pageSize);
    }

    public PageResult<WalletSettlementRecordVO> pageByBusinessIds(List<String> businessIds, PageQueryDTO queryDTO) {
        var pageNo = queryDTO == null || queryDTO.pageNo() == null || queryDTO.pageNo() <= 0 ? 1 : queryDTO.pageNo();
        var pageSize = queryDTO == null || queryDTO.pageSize() == null || queryDTO.pageSize() <= 0 ? 10 : queryDTO.pageSize();
        if (businessIds == null || businessIds.isEmpty()) {
            return PageResult.of(List.of(), 0, pageNo, pageSize);
        }
        var page = new Page<WalletSettlementRecordEntity>(pageNo, pageSize);
        var result = walletSettlementRecordMapper.selectPage(page, Wrappers.<WalletSettlementRecordEntity>lambdaQuery()
                .in(WalletSettlementRecordEntity::getBusinessId, businessIds)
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

    public List<WalletSettlementRecordVO> listRecentByPartnerOrgId(String partnerOrgId, int limit) {
        if (!StringUtils.hasText(partnerOrgId)) {
            return List.of();
        }
        var wrapper = Wrappers.<WalletSettlementRecordEntity>lambdaQuery()
                .eq(WalletSettlementRecordEntity::getPartnerOrgId, partnerOrgId)
                .orderByDesc(WalletSettlementRecordEntity::getUpdatedAt);
        if (limit > 0) {
            wrapper.last("limit " + limit);
        }
        return walletSettlementRecordMapper.selectList(wrapper).stream().map(this::toVO).toList();
    }

    public List<WalletSettlementRecordVO> listRecentByBusinessIds(List<String> businessIds, int limit) {
        if (businessIds == null || businessIds.isEmpty()) {
            return List.of();
        }
        var wrapper = Wrappers.<WalletSettlementRecordEntity>lambdaQuery()
                .in(WalletSettlementRecordEntity::getBusinessId, businessIds)
                .orderByDesc(WalletSettlementRecordEntity::getUpdatedAt);
        if (limit > 0) {
            wrapper.last("limit " + limit);
        }
        return walletSettlementRecordMapper.selectList(wrapper).stream().map(this::toVO).toList();
    }

    public List<WalletSettlementRecordVO> listRecentAll(int limit) {
        var wrapper = Wrappers.<WalletSettlementRecordEntity>lambdaQuery()
                .orderByDesc(WalletSettlementRecordEntity::getUpdatedAt);
        if (limit > 0) {
            wrapper.last("limit " + limit);
        }
        return walletSettlementRecordMapper.selectList(wrapper).stream().map(this::toVO).toList();
    }

    public List<WalletSettlementRecordVO> listByFilters(String partnerOrgId, String billPeriod, String currency, int limit) {
        var wrapper = Wrappers.<WalletSettlementRecordEntity>lambdaQuery()
                .eq(StringUtils.hasText(partnerOrgId), WalletSettlementRecordEntity::getPartnerOrgId, partnerOrgId)
                .eq(StringUtils.hasText(billPeriod), WalletSettlementRecordEntity::getBillPeriod, billPeriod)
                .eq(StringUtils.hasText(currency), WalletSettlementRecordEntity::getCurrency, currency)
                .orderByDesc(WalletSettlementRecordEntity::getUpdatedAt);
        if (limit > 0) {
            wrapper.last("limit " + limit);
        }
        return walletSettlementRecordMapper.selectList(wrapper).stream().map(this::toVO).toList();
    }

    public Optional<WalletSettlementRecordVO> findBySettlementRecordId(String settlementRecordId) {
        if (!StringUtils.hasText(settlementRecordId)) {
            return Optional.empty();
        }
        return Optional.ofNullable(walletSettlementRecordMapper.selectOne(Wrappers.<WalletSettlementRecordEntity>lambdaQuery()
                        .eq(WalletSettlementRecordEntity::getSettlementRecordId, settlementRecordId)
                        .last("limit 1")))
                .map(this::toVO);
    }

    public void markManualReview(String settlementRecordId, String message) {
        if (!StringUtils.hasText(settlementRecordId)) {
            return;
        }
        walletSettlementRecordMapper.update(null, Wrappers.<WalletSettlementRecordEntity>lambdaUpdate()
                .set(WalletSettlementRecordEntity::getReconciliationStatus, "MANUAL_REVIEW")
                .set(WalletSettlementRecordEntity::getReconciliationMessage, StringUtils.hasText(message) ? message : "已进入人工复核")
                .set(WalletSettlementRecordEntity::getUpdatedAt, LocalDateTime.now())
                .eq(WalletSettlementRecordEntity::getSettlementRecordId, settlementRecordId));
    }

    public WalletSettlementSummaryVO summary() {
        var records = walletSettlementRecordMapper.selectList(Wrappers.<WalletSettlementRecordEntity>lambdaQuery());
        return summarize(records);
    }

    public WalletSettlementSummaryVO summaryByPartnerOrgId(String partnerOrgId) {
        if (!StringUtils.hasText(partnerOrgId)) {
            return summarize(List.of());
        }
        return summarize(walletSettlementRecordMapper.selectList(Wrappers.<WalletSettlementRecordEntity>lambdaQuery()
                .eq(WalletSettlementRecordEntity::getPartnerOrgId, partnerOrgId)));
    }

    public WalletSettlementSummaryVO summaryByBusinessIds(List<String> businessIds) {
        if (businessIds == null || businessIds.isEmpty()) {
            return summarize(List.of());
        }
        return summarize(walletSettlementRecordMapper.selectList(Wrappers.<WalletSettlementRecordEntity>lambdaQuery()
                .in(WalletSettlementRecordEntity::getBusinessId, businessIds)));
    }

    public WalletSettlementSummaryVO reconcileAll() {
        var records = walletSettlementRecordMapper.selectList(Wrappers.<WalletSettlementRecordEntity>lambdaQuery()
                .ne(WalletSettlementRecordEntity::getReconciliationStatus, "MATCHED")
                .or()
                .isNull(WalletSettlementRecordEntity::getReconciliationStatus));
        reconcile(records);
        return summary();
    }

    public WalletSettlementSummaryVO reconcileByPartnerOrgId(String partnerOrgId) {
        if (!StringUtils.hasText(partnerOrgId)) {
            return summarize(List.of());
        }
        var records = walletSettlementRecordMapper.selectList(Wrappers.<WalletSettlementRecordEntity>lambdaQuery()
                .eq(WalletSettlementRecordEntity::getPartnerOrgId, partnerOrgId));
        reconcile(records);
        return summaryByPartnerOrgId(partnerOrgId);
    }

    public WalletSettlementSummaryVO reconcileByBusinessIds(List<String> businessIds) {
        if (businessIds == null || businessIds.isEmpty()) {
            return summarize(List.of());
        }
        var records = walletSettlementRecordMapper.selectList(Wrappers.<WalletSettlementRecordEntity>lambdaQuery()
                .in(WalletSettlementRecordEntity::getBusinessId, businessIds));
        reconcile(records);
        return summaryByBusinessIds(businessIds);
    }

    private void reconcile(List<WalletSettlementRecordEntity> records) {
        var now = LocalDateTime.now();
        for (var record : records) {
            var matched = "SETTLED".equals(record.getSettlementStatus()) || "SUCCESS".equals(record.getSettlementStatus()) || "RECORDED".equals(record.getSettlementStatus());
            record.setReconciliationStatus(matched ? "MATCHED" : "EXCEPTION");
            record.setReconciliationMessage(matched ? "本地台账与钱包状态一致" : "结算状态异常，需人工复核：" + defaultValue(record.getErrorMessage(), "-"));
            record.setReconciledAt(now);
            record.setUpdatedAt(now);
            walletSettlementRecordMapper.updateById(record);
        }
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
                entity.getBillPeriod(),
                defaultValue(entity.getReconciliationStatus(), "PENDING"),
                entity.getReconciliationMessage(),
                entity.getReconciledAt() == null ? "-" : entity.getReconciledAt().format(DISPLAY_TIME_FORMATTER),
                entity.getErrorMessage(),
                entity.getUpdatedAt() == null ? "-" : entity.getUpdatedAt().format(DISPLAY_TIME_FORMATTER));
    }

    private WalletSettlementSummaryVO summarize(List<WalletSettlementRecordEntity> records) {
        var statusCounts = new LinkedHashMap<String, Long>();
        var totalAmount = BigDecimal.ZERO;
        var reconciled = 0L;
        var exceptions = 0L;
        for (var record : records) {
            statusCounts.merge(defaultValue(record.getSettlementStatus(), "UNKNOWN"), 1L, Long::sum);
            if (record.getAmount() != null) {
                totalAmount = totalAmount.add(record.getAmount());
            }
            if ("MATCHED".equals(record.getReconciliationStatus())) {
                reconciled++;
            }
            if ("EXCEPTION".equals(record.getReconciliationStatus())) {
                exceptions++;
            }
        }
        return new WalletSettlementSummaryVO(records.size(), reconciled, exceptions, totalAmount, statusCounts);
    }

    private String defaultValue(String value, String defaultValue) {
        return StringUtils.hasText(value) ? value : defaultValue;
    }
}
