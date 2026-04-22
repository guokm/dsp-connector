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
import org.tds.enterprise.foundation.integration.wallet.contract.dto.SettlementReviewResolveDTO;
import org.tds.enterprise.foundation.integration.wallet.contract.vo.WalletSettlementReviewRequestVO;
import org.tds.enterprise.foundation.integration.wallet.persistence.entity.WalletSettlementReviewRequestEntity;
import org.tds.enterprise.foundation.integration.wallet.persistence.mapper.WalletSettlementReviewRequestMapper;
import org.tds.enterprise.foundation.tenant.TenantContext;

/**
 * 钱包结算复核申请仓储。
 */
@Repository
public class WalletSettlementReviewRequestRepository {
    private static final DateTimeFormatter DISPLAY_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final WalletSettlementReviewRequestMapper mapper;

    public WalletSettlementReviewRequestRepository(WalletSettlementReviewRequestMapper mapper) {
        this.mapper = mapper;
    }

    public WalletSettlementReviewRequestVO create(
            String settlementRecordId,
            String partnerOrgId,
            String reason,
            TenantContext context) {
        var now = LocalDateTime.now();
        var entity = new WalletSettlementReviewRequestEntity();
        entity.setReviewRequestId("review-" + UUID.randomUUID().toString().substring(0, 8));
        entity.setSettlementRecordId(settlementRecordId);
        entity.setPartnerOrgId(partnerOrgId);
        entity.setRequesterUserId(context.userId());
        entity.setRequesterName(context.displayName());
        entity.setRequesterType(context.userType());
        entity.setReason(reason);
        entity.setReviewStatus("PENDING");
        entity.setCreatedAt(now);
        entity.setUpdatedAt(now);
        mapper.insert(entity);
        return toVO(entity);
    }

    public PageResult<WalletSettlementReviewRequestVO> page(PageQueryDTO queryDTO) {
        var pageNo = queryDTO == null || queryDTO.pageNo() == null || queryDTO.pageNo() <= 0 ? 1 : queryDTO.pageNo();
        var pageSize = queryDTO == null || queryDTO.pageSize() == null || queryDTO.pageSize() <= 0 ? 10 : queryDTO.pageSize();
        var page = new Page<WalletSettlementReviewRequestEntity>(pageNo, pageSize);
        var result = mapper.selectPage(page, Wrappers.<WalletSettlementReviewRequestEntity>lambdaQuery()
                .eq(queryDTO != null && StringUtils.hasText(queryDTO.status()), WalletSettlementReviewRequestEntity::getReviewStatus, queryDTO.status())
                .and(queryDTO != null && StringUtils.hasText(queryDTO.keyword()), wrapper -> wrapper
                        .like(WalletSettlementReviewRequestEntity::getSettlementRecordId, queryDTO.keyword())
                        .or()
                        .like(WalletSettlementReviewRequestEntity::getPartnerOrgId, queryDTO.keyword())
                        .or()
                        .like(WalletSettlementReviewRequestEntity::getRequesterName, queryDTO.keyword()))
                .orderByDesc(WalletSettlementReviewRequestEntity::getCreatedAt));
        return PageResult.of(result.getRecords().stream().map(this::toVO).toList(), result.getTotal(), pageNo, pageSize);
    }

    public WalletSettlementReviewRequestVO resolve(SettlementReviewResolveDTO command, String reviewerName) {
        if (command == null || !StringUtils.hasText(command.reviewRequestId())) {
            throw new BusinessException("复核申请编号不能为空");
        }
        var entity = mapper.selectOne(Wrappers.<WalletSettlementReviewRequestEntity>lambdaQuery()
                .eq(WalletSettlementReviewRequestEntity::getReviewRequestId, command.reviewRequestId())
                .last("limit 1"));
        if (entity == null) {
            throw new BusinessException("未找到复核申请");
        }
        entity.setReviewStatus("RESOLVED");
        entity.setReviewerName(reviewerName);
        entity.setReviewResult(StringUtils.hasText(command.reviewResult()) ? command.reviewResult() : "RESOLVED");
        entity.setReviewComment(command.reviewComment());
        entity.setResolvedAt(LocalDateTime.now());
        entity.setUpdatedAt(LocalDateTime.now());
        mapper.updateById(entity);
        return toVO(entity);
    }

    private WalletSettlementReviewRequestVO toVO(WalletSettlementReviewRequestEntity entity) {
        return new WalletSettlementReviewRequestVO(
                entity.getReviewRequestId(),
                entity.getSettlementRecordId(),
                entity.getPartnerOrgId(),
                entity.getRequesterName(),
                entity.getRequesterType(),
                entity.getReason(),
                entity.getReviewStatus(),
                entity.getReviewerName(),
                entity.getReviewResult(),
                entity.getReviewComment(),
                entity.getResolvedAt() == null ? "-" : entity.getResolvedAt().format(DISPLAY_TIME_FORMATTER),
                entity.getCreatedAt() == null ? "-" : entity.getCreatedAt().format(DISPLAY_TIME_FORMATTER));
    }
}
