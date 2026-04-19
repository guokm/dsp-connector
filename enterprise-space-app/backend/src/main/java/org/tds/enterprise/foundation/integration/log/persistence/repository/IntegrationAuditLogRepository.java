package org.tds.enterprise.foundation.integration.log.persistence.repository;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import java.time.LocalDateTime;
import org.springframework.stereotype.Repository;
import org.tds.enterprise.foundation.integration.log.IntegrationAuditRecord;
import org.tds.enterprise.foundation.api.PageResult;
import org.tds.enterprise.foundation.contract.dto.PageQueryDTO;
import org.tds.enterprise.foundation.integration.log.persistence.entity.IntegrationAuditLogEntity;
import org.tds.enterprise.foundation.integration.log.persistence.mapper.IntegrationAuditLogMapper;

/**
 * 集成审计日志仓储。
 */
@Repository
public class IntegrationAuditLogRepository {
    private final IntegrationAuditLogMapper integrationAuditLogMapper;

    public IntegrationAuditLogRepository(IntegrationAuditLogMapper integrationAuditLogMapper) {
        this.integrationAuditLogMapper = integrationAuditLogMapper;
    }

    public void save(IntegrationAuditRecord record) {
        var entity = new IntegrationAuditLogEntity();
        entity.setRequestId(record.requestId());
        entity.setTenantId(record.tenantId());
        entity.setOrgId(record.orgId());
        entity.setUserId(record.userId());
        entity.setBusinessType(record.businessType());
        entity.setBusinessId(record.businessId());
        entity.setIntegrationTarget(record.integrationTarget());
        entity.setOperationName(record.operationName());
        entity.setRequestSummary(record.requestSummary());
        entity.setResponseSummary(record.responseSummary());
        entity.setSuccessFlag(record.success());
        entity.setErrorMessage(record.errorMessage());
        entity.setDurationMs(record.durationMs());
        entity.setCreatedAt(LocalDateTime.now());
        integrationAuditLogMapper.insert(entity);
    }

    public long countFailedRecords() {
        return integrationAuditLogMapper.selectCount(Wrappers.<IntegrationAuditLogEntity>lambdaQuery()
                .eq(IntegrationAuditLogEntity::getSuccessFlag, Boolean.FALSE));
    }

    public PageResult<IntegrationAuditLogEntity> pageLogs(PageQueryDTO queryDTO) {
        var pageNo = queryDTO == null || queryDTO.pageNo() == null || queryDTO.pageNo() <= 0 ? 1 : queryDTO.pageNo();
        var pageSize = queryDTO == null || queryDTO.pageSize() == null || queryDTO.pageSize() <= 0 ? 10 : queryDTO.pageSize();
        var page = new Page<IntegrationAuditLogEntity>(pageNo, pageSize);
        var result = integrationAuditLogMapper.selectPage(page, Wrappers.<IntegrationAuditLogEntity>lambdaQuery()
                .orderByDesc(IntegrationAuditLogEntity::getCreatedAt));
        return PageResult.of(result.getRecords(), result.getTotal(), pageNo, pageSize);
    }
}
