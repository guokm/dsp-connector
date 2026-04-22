package org.tds.enterprise.foundation.integration.wallet.persistence.repository;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Repository;
import org.springframework.util.StringUtils;
import org.tds.enterprise.foundation.api.PageResult;
import org.tds.enterprise.foundation.contract.dto.PageQueryDTO;
import org.tds.enterprise.foundation.integration.wallet.contract.vo.WalletBillingStatementVO;
import org.tds.enterprise.foundation.integration.wallet.contract.vo.WalletSettlementRecordVO;
import org.tds.enterprise.foundation.integration.wallet.persistence.entity.WalletBillingStatementEntity;
import org.tds.enterprise.foundation.integration.wallet.persistence.mapper.WalletBillingStatementMapper;

/**
 * 钱包账单仓储。
 */
@Repository
public class WalletBillingStatementRepository {
    private static final DateTimeFormatter DISPLAY_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final WalletBillingStatementMapper mapper;

    public WalletBillingStatementRepository(WalletBillingStatementMapper mapper) {
        this.mapper = mapper;
    }

    public WalletBillingStatementVO saveGenerated(
            String partnerOrgId,
            String walletUserId,
            String subjectType,
            String billPeriod,
            String billCycle,
            String currency,
            List<WalletSettlementRecordVO> records,
            String generatedBy) {
        var now = LocalDateTime.now();
        var normalizedPartnerOrgId = defaultValue(partnerOrgId, "-");
        var normalizedCurrency = defaultValue(currency, "POINT");
        var entity = mapper.selectOne(Wrappers.<WalletBillingStatementEntity>lambdaQuery()
                .eq(WalletBillingStatementEntity::getPartnerOrgId, normalizedPartnerOrgId)
                .eq(WalletBillingStatementEntity::getBillPeriod, billPeriod)
                .eq(WalletBillingStatementEntity::getCurrency, normalizedCurrency)
                .last("limit 1"));
        if (entity == null) {
            entity = new WalletBillingStatementEntity();
            entity.setStatementId("stmt-" + UUID.randomUUID().toString().substring(0, 8));
            entity.setStatementNo("BILL-" + billPeriod + "-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase());
            entity.setPartnerOrgId(normalizedPartnerOrgId);
            entity.setCurrency(normalizedCurrency);
            entity.setBillPeriod(billPeriod);
            entity.setCreatedAt(now);
        }
        var summary = summarize(records);
        entity.setWalletUserId(walletUserId);
        entity.setSubjectType(defaultValue(subjectType, "PARTNER_ORG"));
        entity.setBillCycle(defaultValue(billCycle, "MONTHLY"));
        entity.setRecordCount(records == null ? 0 : records.size());
        entity.setTotalAmount(summary.totalAmount());
        entity.setSettledAmount(summary.settledAmount());
        entity.setPendingAmount(summary.pendingAmount());
        entity.setExceptionAmount(summary.exceptionAmount());
        entity.setStatementStatus(summary.exceptionAmount().compareTo(BigDecimal.ZERO) > 0 ? "NEEDS_REVIEW" : "GENERATED");
        entity.setGeneratedBy(generatedBy);
        entity.setGeneratedAt(now);
        entity.setUpdatedAt(now);
        if (entity.getId() == null) {
            mapper.insert(entity);
        } else {
            mapper.updateById(entity);
        }
        return toVO(entity);
    }

    public PageResult<WalletBillingStatementVO> page(PageQueryDTO queryDTO) {
        var pageNo = queryDTO == null || queryDTO.pageNo() == null || queryDTO.pageNo() <= 0 ? 1 : queryDTO.pageNo();
        var pageSize = queryDTO == null || queryDTO.pageSize() == null || queryDTO.pageSize() <= 0 ? 10 : queryDTO.pageSize();
        var page = new Page<WalletBillingStatementEntity>(pageNo, pageSize);
        var result = mapper.selectPage(page, Wrappers.<WalletBillingStatementEntity>lambdaQuery()
                .eq(queryDTO != null && StringUtils.hasText(queryDTO.status()), WalletBillingStatementEntity::getStatementStatus, queryDTO.status())
                .and(queryDTO != null && StringUtils.hasText(queryDTO.keyword()), wrapper -> wrapper
                        .like(WalletBillingStatementEntity::getStatementId, queryDTO.keyword())
                        .or()
                        .like(WalletBillingStatementEntity::getStatementNo, queryDTO.keyword())
                        .or()
                        .like(WalletBillingStatementEntity::getPartnerOrgId, queryDTO.keyword())
                        .or()
                        .like(WalletBillingStatementEntity::getBillPeriod, queryDTO.keyword()))
                .orderByDesc(WalletBillingStatementEntity::getUpdatedAt));
        return PageResult.of(result.getRecords().stream().map(this::toVO).toList(), result.getTotal(), pageNo, pageSize);
    }

    public Optional<WalletBillingStatementVO> findByStatementId(String statementId) {
        if (!StringUtils.hasText(statementId)) {
            return Optional.empty();
        }
        return Optional.ofNullable(mapper.selectOne(Wrappers.<WalletBillingStatementEntity>lambdaQuery()
                        .eq(WalletBillingStatementEntity::getStatementId, statementId)
                        .last("limit 1")))
                .map(this::toVO);
    }

    private StatementAmountSummary summarize(List<WalletSettlementRecordVO> records) {
        var total = BigDecimal.ZERO;
        var settled = BigDecimal.ZERO;
        var pending = BigDecimal.ZERO;
        var exception = BigDecimal.ZERO;
        if (records == null) {
            return new StatementAmountSummary(total, settled, pending, exception);
        }
        for (var record : records) {
            var amount = record.amount() == null ? BigDecimal.ZERO : record.amount();
            total = total.add(amount);
            if (isSettled(record.settlementStatus())) {
                settled = settled.add(amount);
            } else if ("FAILED".equalsIgnoreCase(record.settlementStatus()) || "EXCEPTION".equalsIgnoreCase(record.reconciliationStatus())) {
                exception = exception.add(amount);
            } else {
                pending = pending.add(amount);
            }
        }
        return new StatementAmountSummary(total, settled, pending, exception);
    }

    private boolean isSettled(String status) {
        return "SETTLED".equalsIgnoreCase(status) || "SUCCESS".equalsIgnoreCase(status) || "RECORDED".equalsIgnoreCase(status);
    }

    private WalletBillingStatementVO toVO(WalletBillingStatementEntity entity) {
        return new WalletBillingStatementVO(
                entity.getStatementId(),
                entity.getStatementNo(),
                entity.getPartnerOrgId(),
                entity.getWalletUserId(),
                entity.getSubjectType(),
                entity.getBillPeriod(),
                entity.getBillCycle(),
                entity.getCurrency(),
                entity.getRecordCount(),
                entity.getTotalAmount(),
                entity.getSettledAmount(),
                entity.getPendingAmount(),
                entity.getExceptionAmount(),
                entity.getStatementStatus(),
                entity.getGeneratedBy(),
                format(entity.getGeneratedAt()),
                format(entity.getUpdatedAt()));
    }

    private String format(LocalDateTime time) {
        return time == null ? "-" : time.format(DISPLAY_TIME_FORMATTER);
    }

    private String defaultValue(String value, String defaultValue) {
        return StringUtils.hasText(value) ? value : defaultValue;
    }

    private record StatementAmountSummary(
            BigDecimal totalAmount,
            BigDecimal settledAmount,
            BigDecimal pendingAmount,
            BigDecimal exceptionAmount) {
    }
}
