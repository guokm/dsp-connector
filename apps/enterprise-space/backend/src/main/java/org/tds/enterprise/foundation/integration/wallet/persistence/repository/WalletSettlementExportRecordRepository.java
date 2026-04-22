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
import org.tds.enterprise.foundation.integration.wallet.contract.vo.WalletSettlementExportRecordVO;
import org.tds.enterprise.foundation.integration.wallet.persistence.entity.WalletSettlementExportRecordEntity;
import org.tds.enterprise.foundation.integration.wallet.persistence.mapper.WalletSettlementExportRecordMapper;
import org.tds.enterprise.foundation.tenant.TenantContext;

/**
 * 钱包结算导出记录仓储。
 */
@Repository
public class WalletSettlementExportRecordRepository {
    private static final DateTimeFormatter DISPLAY_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final WalletSettlementExportRecordMapper mapper;

    public WalletSettlementExportRecordRepository(WalletSettlementExportRecordMapper mapper) {
        this.mapper = mapper;
    }

    public WalletSettlementExportRecordVO create(
            String exportType,
            String statementId,
            String settlementRecordId,
            String partnerOrgId,
            String billPeriod,
            String currency,
            String fileFormat,
            TenantContext context) {
        var now = LocalDateTime.now();
        var normalizedExportType = defaultValue(exportType, "SETTLEMENT_NOTE");
        var normalizedFileFormat = defaultValue(fileFormat, "CSV");
        var exportId = "export-" + UUID.randomUUID().toString().substring(0, 8);
        var entity = new WalletSettlementExportRecordEntity();
        entity.setExportId(exportId);
        entity.setExportType(normalizedExportType);
        entity.setStatementId(statementId);
        entity.setSettlementRecordId(settlementRecordId);
        entity.setPartnerOrgId(partnerOrgId);
        entity.setBillPeriod(billPeriod);
        entity.setCurrency(defaultValue(currency, "POINT"));
        entity.setFileFormat(normalizedFileFormat);
        entity.setFileName("%s-%s.%s".formatted(normalizedExportType.toLowerCase(), exportId, normalizedFileFormat.toLowerCase()));
        entity.setExportStatus("GENERATED");
        entity.setDownloadUrl("tds://enterprise-space/wallet-exports/" + entity.getFileName());
        entity.setRequesterUserId(context.userId());
        entity.setRequesterName(context.displayName());
        entity.setGeneratedAt(now);
        entity.setCreatedAt(now);
        mapper.insert(entity);
        return toVO(entity);
    }

    public PageResult<WalletSettlementExportRecordVO> page(PageQueryDTO queryDTO) {
        var pageNo = queryDTO == null || queryDTO.pageNo() == null || queryDTO.pageNo() <= 0 ? 1 : queryDTO.pageNo();
        var pageSize = queryDTO == null || queryDTO.pageSize() == null || queryDTO.pageSize() <= 0 ? 10 : queryDTO.pageSize();
        var page = new Page<WalletSettlementExportRecordEntity>(pageNo, pageSize);
        var result = mapper.selectPage(page, Wrappers.<WalletSettlementExportRecordEntity>lambdaQuery()
                .eq(queryDTO != null && StringUtils.hasText(queryDTO.status()), WalletSettlementExportRecordEntity::getExportStatus, queryDTO.status())
                .and(queryDTO != null && StringUtils.hasText(queryDTO.keyword()), wrapper -> wrapper
                        .like(WalletSettlementExportRecordEntity::getExportId, queryDTO.keyword())
                        .or()
                        .like(WalletSettlementExportRecordEntity::getStatementId, queryDTO.keyword())
                        .or()
                        .like(WalletSettlementExportRecordEntity::getSettlementRecordId, queryDTO.keyword())
                        .or()
                        .like(WalletSettlementExportRecordEntity::getPartnerOrgId, queryDTO.keyword()))
                .orderByDesc(WalletSettlementExportRecordEntity::getCreatedAt));
        return PageResult.of(result.getRecords().stream().map(this::toVO).toList(), result.getTotal(), pageNo, pageSize);
    }

    private WalletSettlementExportRecordVO toVO(WalletSettlementExportRecordEntity entity) {
        return new WalletSettlementExportRecordVO(
                entity.getExportId(),
                entity.getExportType(),
                entity.getStatementId(),
                entity.getSettlementRecordId(),
                entity.getPartnerOrgId(),
                entity.getBillPeriod(),
                entity.getCurrency(),
                entity.getFileName(),
                entity.getFileFormat(),
                entity.getExportStatus(),
                entity.getDownloadUrl(),
                entity.getRequesterName(),
                format(entity.getGeneratedAt()),
                format(entity.getCreatedAt()));
    }

    private String format(LocalDateTime time) {
        return time == null ? "-" : time.format(DISPLAY_TIME_FORMATTER);
    }

    private String defaultValue(String value, String defaultValue) {
        return StringUtils.hasText(value) ? value : defaultValue;
    }
}
