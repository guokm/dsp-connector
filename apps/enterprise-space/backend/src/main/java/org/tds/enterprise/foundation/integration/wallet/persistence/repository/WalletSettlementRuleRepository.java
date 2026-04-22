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
import org.tds.enterprise.foundation.integration.wallet.contract.dto.SettlementRuleSaveDTO;
import org.tds.enterprise.foundation.integration.wallet.contract.vo.WalletSettlementRuleVO;
import org.tds.enterprise.foundation.integration.wallet.persistence.entity.WalletSettlementRuleEntity;
import org.tds.enterprise.foundation.integration.wallet.persistence.mapper.WalletSettlementRuleMapper;

/**
 * 钱包结算规则仓储。
 */
@Repository
public class WalletSettlementRuleRepository {
    private static final DateTimeFormatter DISPLAY_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final WalletSettlementRuleMapper mapper;

    public WalletSettlementRuleRepository(WalletSettlementRuleMapper mapper) {
        this.mapper = mapper;
    }

    public WalletSettlementRuleVO save(SettlementRuleSaveDTO command, String updatedBy) {
        var now = LocalDateTime.now();
        WalletSettlementRuleEntity entity = null;
        if (command != null && StringUtils.hasText(command.ruleId())) {
            entity = mapper.selectOne(Wrappers.<WalletSettlementRuleEntity>lambdaQuery()
                    .eq(WalletSettlementRuleEntity::getRuleId, command.ruleId())
                    .last("limit 1"));
        }
        if (entity == null) {
            entity = new WalletSettlementRuleEntity();
            entity.setRuleId("rule-" + UUID.randomUUID().toString().substring(0, 8));
            entity.setCreatedAt(now);
        }
        entity.setPartnerOrgId(command == null ? null : command.partnerOrgId());
        entity.setSubjectType(defaultValue(command == null ? null : command.subjectType(), "PARTNER_ORG"));
        entity.setCurrency(defaultValue(command == null ? null : command.currency(), "POINT"));
        entity.setBillCycle(defaultValue(command == null ? null : command.billCycle(), "MONTHLY"));
        entity.setSettlementRatioBps(command == null || command.settlementRatioBps() == null ? 10000 : command.settlementRatioBps());
        entity.setMinSettlementAmount(command == null || command.minSettlementAmount() == null ? BigDecimal.ZERO : command.minSettlementAmount());
        entity.setAutoReconcileFlag(command == null || command.autoReconcileFlag() == null || command.autoReconcileFlag());
        entity.setMultiCurrencyFlag(command != null && Boolean.TRUE.equals(command.multiCurrencyFlag()));
        entity.setStatus(defaultValue(command == null ? null : command.status(), "ENABLED"));
        entity.setEffectiveFrom(command == null ? null : command.effectiveFrom());
        entity.setEffectiveTo(command == null ? null : command.effectiveTo());
        entity.setUpdatedBy(updatedBy);
        entity.setUpdatedAt(now);
        if (entity.getId() == null) {
            mapper.insert(entity);
        } else {
            mapper.updateById(entity);
        }
        return toVO(entity);
    }

    public PageResult<WalletSettlementRuleVO> page(PageQueryDTO queryDTO) {
        var pageNo = queryDTO == null || queryDTO.pageNo() == null || queryDTO.pageNo() <= 0 ? 1 : queryDTO.pageNo();
        var pageSize = queryDTO == null || queryDTO.pageSize() == null || queryDTO.pageSize() <= 0 ? 10 : queryDTO.pageSize();
        var page = new Page<WalletSettlementRuleEntity>(pageNo, pageSize);
        var result = mapper.selectPage(page, Wrappers.<WalletSettlementRuleEntity>lambdaQuery()
                .eq(queryDTO != null && StringUtils.hasText(queryDTO.status()), WalletSettlementRuleEntity::getStatus, queryDTO.status())
                .and(queryDTO != null && StringUtils.hasText(queryDTO.keyword()), wrapper -> wrapper
                        .like(WalletSettlementRuleEntity::getRuleId, queryDTO.keyword())
                        .or()
                        .like(WalletSettlementRuleEntity::getPartnerOrgId, queryDTO.keyword())
                        .or()
                        .like(WalletSettlementRuleEntity::getCurrency, queryDTO.keyword())
                        .or()
                        .like(WalletSettlementRuleEntity::getBillCycle, queryDTO.keyword()))
                .orderByDesc(WalletSettlementRuleEntity::getUpdatedAt));
        return PageResult.of(result.getRecords().stream().map(this::toVO).toList(), result.getTotal(), pageNo, pageSize);
    }

    private WalletSettlementRuleVO toVO(WalletSettlementRuleEntity entity) {
        return new WalletSettlementRuleVO(
                entity.getRuleId(),
                entity.getPartnerOrgId(),
                entity.getSubjectType(),
                entity.getCurrency(),
                entity.getBillCycle(),
                entity.getSettlementRatioBps(),
                entity.getMinSettlementAmount(),
                entity.getAutoReconcileFlag(),
                entity.getMultiCurrencyFlag(),
                entity.getStatus(),
                entity.getEffectiveFrom(),
                entity.getEffectiveTo(),
                entity.getUpdatedBy(),
                entity.getUpdatedAt() == null ? "-" : entity.getUpdatedAt().format(DISPLAY_TIME_FORMATTER));
    }

    private String defaultValue(String value, String defaultValue) {
        return StringUtils.hasText(value) ? value : defaultValue;
    }
}
