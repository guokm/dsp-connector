package org.tds.enterprise.foundation.integration.wallet.persistence.repository;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.UUID;
import org.springframework.stereotype.Repository;
import org.springframework.util.StringUtils;
import org.tds.enterprise.foundation.api.PageResult;
import org.tds.enterprise.foundation.contract.dto.PageQueryDTO;
import org.tds.enterprise.foundation.exception.BusinessException;
import org.tds.enterprise.foundation.integration.wallet.contract.dto.SettlementAppealResolveDTO;
import org.tds.enterprise.foundation.integration.wallet.contract.vo.WalletSettlementAppealRequestVO;
import org.tds.enterprise.foundation.integration.wallet.persistence.entity.WalletSettlementAppealRequestEntity;
import org.tds.enterprise.foundation.integration.wallet.persistence.mapper.WalletSettlementAppealRequestMapper;
import org.tds.enterprise.foundation.tenant.TenantContext;

/**
 * 钱包结算异常申诉仓储。
 */
@Repository
public class WalletSettlementAppealRepository {
    private static final DateTimeFormatter DISPLAY_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final WalletSettlementAppealRequestMapper mapper;

    public WalletSettlementAppealRepository(WalletSettlementAppealRequestMapper mapper) {
        this.mapper = mapper;
    }

    public WalletSettlementAppealRequestVO create(
            String settlementRecordId,
            String statementId,
            String partnerOrgId,
            String reason,
            TenantContext context) {
        var now = LocalDateTime.now();
        var entity = new WalletSettlementAppealRequestEntity();
        entity.setAppealRequestId("appeal-" + UUID.randomUUID().toString().substring(0, 8));
        entity.setSettlementRecordId(settlementRecordId);
        entity.setStatementId(statementId);
        entity.setPartnerOrgId(partnerOrgId);
        entity.setRequesterUserId(context.userId());
        entity.setRequesterName(context.displayName());
        entity.setRequesterType(context.userType());
        entity.setReason(reason);
        entity.setAppealStatus("PENDING");
        entity.setCreatedAt(now);
        entity.setUpdatedAt(now);
        mapper.insert(entity);
        return toVO(entity);
    }

    public PageResult<WalletSettlementAppealRequestVO> page(PageQueryDTO queryDTO) {
        var pageNo = queryDTO == null || queryDTO.pageNo() == null || queryDTO.pageNo() <= 0 ? 1 : queryDTO.pageNo();
        var pageSize = queryDTO == null || queryDTO.pageSize() == null || queryDTO.pageSize() <= 0 ? 10 : queryDTO.pageSize();
        var page = new Page<WalletSettlementAppealRequestEntity>(pageNo, pageSize);
        var result = mapper.selectPage(page, Wrappers.<WalletSettlementAppealRequestEntity>lambdaQuery()
                .eq(queryDTO != null && StringUtils.hasText(queryDTO.status()), WalletSettlementAppealRequestEntity::getAppealStatus, queryDTO.status())
                .and(queryDTO != null && StringUtils.hasText(queryDTO.keyword()), wrapper -> wrapper
                        .like(WalletSettlementAppealRequestEntity::getAppealRequestId, queryDTO.keyword())
                        .or()
                        .like(WalletSettlementAppealRequestEntity::getSettlementRecordId, queryDTO.keyword())
                        .or()
                        .like(WalletSettlementAppealRequestEntity::getPartnerOrgId, queryDTO.keyword())
                        .or()
                        .like(WalletSettlementAppealRequestEntity::getRequesterName, queryDTO.keyword()))
                .orderByDesc(WalletSettlementAppealRequestEntity::getCreatedAt));
        return PageResult.of(result.getRecords().stream().map(this::toVO).toList(), result.getTotal(), pageNo, pageSize);
    }

    public WalletSettlementAppealRequestVO resolve(SettlementAppealResolveDTO command, String resolverName) {
        if (command == null || !StringUtils.hasText(command.appealRequestId())) {
            throw new BusinessException("申诉编号不能为空");
        }
        var entity = mapper.selectOne(Wrappers.<WalletSettlementAppealRequestEntity>lambdaQuery()
                .eq(WalletSettlementAppealRequestEntity::getAppealRequestId, command.appealRequestId())
                .last("limit 1"));
        if (entity == null) {
            throw new BusinessException("未找到结算申诉");
        }
        entity.setAppealStatus("RESOLVED");
        entity.setResolverName(resolverName);
        entity.setAppealResult(StringUtils.hasText(command.appealResult()) ? command.appealResult() : "RESOLVED");
        entity.setAppealComment(command.appealComment());
        entity.setResolvedAt(LocalDateTime.now());
        entity.setUpdatedAt(LocalDateTime.now());
        mapper.updateById(entity);
        return toVO(entity);
    }

    private WalletSettlementAppealRequestVO toVO(WalletSettlementAppealRequestEntity entity) {
        return new WalletSettlementAppealRequestVO(
                entity.getAppealRequestId(),
                entity.getSettlementRecordId(),
                entity.getStatementId(),
                entity.getPartnerOrgId(),
                entity.getRequesterName(),
                entity.getRequesterType(),
                entity.getReason(),
                entity.getAppealStatus(),
                entity.getResolverName(),
                entity.getAppealResult(),
                entity.getAppealComment(),
                format(entity.getResolvedAt()),
                format(entity.getCreatedAt()));
    }

    private String format(LocalDateTime time) {
        return time == null ? "-" : time.format(DISPLAY_TIME_FORMATTER);
    }
}
