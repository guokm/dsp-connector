package org.tds.enterprise.domain.audit.infrastructure.persistence.repository;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import java.time.LocalDateTime;
import java.util.UUID;
import org.springframework.stereotype.Repository;
import org.tds.enterprise.domain.audit.infrastructure.persistence.entity.LoginAuditLogEntity;
import org.tds.enterprise.domain.audit.infrastructure.persistence.entity.NotificationRecordEntity;
import org.tds.enterprise.domain.audit.infrastructure.persistence.entity.OperationAuditLogEntity;
import org.tds.enterprise.domain.audit.infrastructure.persistence.mapper.LoginAuditLogMapper;
import org.tds.enterprise.domain.audit.infrastructure.persistence.mapper.NotificationRecordMapper;
import org.tds.enterprise.domain.audit.infrastructure.persistence.mapper.OperationAuditLogMapper;
import org.tds.enterprise.foundation.api.PageResult;
import org.tds.enterprise.foundation.contract.dto.PageQueryDTO;

/**
 * 审计轨迹仓储。
 */
@Repository
public class AuditTrailRepository {
    private final LoginAuditLogMapper loginAuditLogMapper;
    private final OperationAuditLogMapper operationAuditLogMapper;
    private final NotificationRecordMapper notificationRecordMapper;

    public AuditTrailRepository(
            LoginAuditLogMapper loginAuditLogMapper,
            OperationAuditLogMapper operationAuditLogMapper,
            NotificationRecordMapper notificationRecordMapper) {
        this.loginAuditLogMapper = loginAuditLogMapper;
        this.operationAuditLogMapper = operationAuditLogMapper;
        this.notificationRecordMapper = notificationRecordMapper;
    }

    public void saveLoginAudit(
            String tenantId,
            String username,
            String userType,
            boolean success,
            String failureReasonCode,
            String errorMessage,
            LocalDateTime lockedUntil) {
        var entity = new LoginAuditLogEntity();
        entity.setTenantId(tenantId);
        entity.setUsername(username);
        entity.setUserType(userType);
        entity.setSuccessFlag(success);
        entity.setFailureReasonCode(failureReasonCode);
        entity.setErrorMessage(errorMessage);
        entity.setLockedUntil(lockedUntil);
        entity.setCreatedAt(LocalDateTime.now());
        loginAuditLogMapper.insert(entity);
    }

    public void saveOperationAudit(
            String businessType,
            String businessId,
            String operationName,
            String operatorName,
            String resultStatus,
            String detailSummary) {
        var entity = new OperationAuditLogEntity();
        entity.setOperationId("op-" + UUID.randomUUID().toString().substring(0, 8));
        entity.setBusinessType(businessType);
        entity.setBusinessId(businessId);
        entity.setOperationName(operationName);
        entity.setOperatorName(operatorName);
        entity.setResultStatus(resultStatus);
        entity.setDetailSummary(detailSummary);
        entity.setCreatedAt(LocalDateTime.now());
        operationAuditLogMapper.insert(entity);
    }

    public void saveNotification(String recipient, String title, String content) {
        var entity = new NotificationRecordEntity();
        entity.setNotificationId("notice-" + UUID.randomUUID().toString().substring(0, 8));
        entity.setRecipient(recipient);
        entity.setTitle(title);
        entity.setContent(content);
        entity.setReadFlag(Boolean.FALSE);
        entity.setCreatedAt(LocalDateTime.now());
        notificationRecordMapper.insert(entity);
    }

    public PageResult<LoginAuditLogEntity> pageLoginAudits(PageQueryDTO queryDTO) {
        var pageNo = queryDTO == null || queryDTO.pageNo() == null || queryDTO.pageNo() <= 0 ? 1 : queryDTO.pageNo();
        var pageSize = queryDTO == null || queryDTO.pageSize() == null || queryDTO.pageSize() <= 0 ? 10 : queryDTO.pageSize();
        var page = new Page<LoginAuditLogEntity>(pageNo, pageSize);
        var result = loginAuditLogMapper.selectPage(page, Wrappers.<LoginAuditLogEntity>lambdaQuery()
                .like(queryDTO != null && queryDTO.keyword() != null && !queryDTO.keyword().isBlank(), LoginAuditLogEntity::getUsername, queryDTO.keyword())
                .orderByDesc(LoginAuditLogEntity::getCreatedAt));
        return PageResult.of(result.getRecords(), result.getTotal(), pageNo, pageSize);
    }

    public PageResult<OperationAuditLogEntity> pageOperationAudits(PageQueryDTO queryDTO) {
        var pageNo = queryDTO == null || queryDTO.pageNo() == null || queryDTO.pageNo() <= 0 ? 1 : queryDTO.pageNo();
        var pageSize = queryDTO == null || queryDTO.pageSize() == null || queryDTO.pageSize() <= 0 ? 10 : queryDTO.pageSize();
        var page = new Page<OperationAuditLogEntity>(pageNo, pageSize);
        var result = operationAuditLogMapper.selectPage(page, Wrappers.<OperationAuditLogEntity>lambdaQuery()
                .and(queryDTO != null && queryDTO.keyword() != null && !queryDTO.keyword().isBlank(), wrapper -> wrapper
                        .like(OperationAuditLogEntity::getOperationName, queryDTO.keyword())
                        .or()
                        .like(OperationAuditLogEntity::getBusinessId, queryDTO.keyword())
                        .or()
                        .like(OperationAuditLogEntity::getBusinessType, queryDTO.keyword())
                        .or()
                        .like(OperationAuditLogEntity::getOperatorName, queryDTO.keyword()))
                .orderByDesc(OperationAuditLogEntity::getCreatedAt));
        return PageResult.of(result.getRecords(), result.getTotal(), pageNo, pageSize);
    }

    public PageResult<OperationAuditLogEntity> pageOperationAuditsByBusinessId(String businessId, PageQueryDTO queryDTO) {
        var pageNo = queryDTO == null || queryDTO.pageNo() == null || queryDTO.pageNo() <= 0 ? 1 : queryDTO.pageNo();
        var pageSize = queryDTO == null || queryDTO.pageSize() == null || queryDTO.pageSize() <= 0 ? 10 : queryDTO.pageSize();
        var page = new Page<OperationAuditLogEntity>(pageNo, pageSize);
        var result = operationAuditLogMapper.selectPage(page, Wrappers.<OperationAuditLogEntity>lambdaQuery()
                .eq(OperationAuditLogEntity::getBusinessId, businessId)
                .and(queryDTO != null && queryDTO.keyword() != null && !queryDTO.keyword().isBlank(), wrapper -> wrapper
                        .like(OperationAuditLogEntity::getOperationName, queryDTO.keyword())
                        .or()
                        .like(OperationAuditLogEntity::getBusinessType, queryDTO.keyword())
                        .or()
                        .like(OperationAuditLogEntity::getOperatorName, queryDTO.keyword()))
                .orderByDesc(OperationAuditLogEntity::getCreatedAt));
        return PageResult.of(result.getRecords(), result.getTotal(), pageNo, pageSize);
    }

    public PageResult<NotificationRecordEntity> pageNotifications(PageQueryDTO queryDTO, String recipient) {
        var pageNo = queryDTO == null || queryDTO.pageNo() == null || queryDTO.pageNo() <= 0 ? 1 : queryDTO.pageNo();
        var pageSize = queryDTO == null || queryDTO.pageSize() == null || queryDTO.pageSize() <= 0 ? 10 : queryDTO.pageSize();
        var page = new Page<NotificationRecordEntity>(pageNo, pageSize);
        var result = notificationRecordMapper.selectPage(page, Wrappers.<NotificationRecordEntity>lambdaQuery()
                .eq(recipient != null && !recipient.isBlank(), NotificationRecordEntity::getRecipient, recipient)
                .orderByDesc(NotificationRecordEntity::getCreatedAt));
        return PageResult.of(result.getRecords(), result.getTotal(), pageNo, pageSize);
    }

    public void markNotificationRead(String notificationId, String recipient) {
        notificationRecordMapper.update(null, Wrappers.<NotificationRecordEntity>lambdaUpdate()
                .set(NotificationRecordEntity::getReadFlag, Boolean.TRUE)
                .eq(NotificationRecordEntity::getNotificationId, notificationId)
                .eq(recipient != null && !recipient.isBlank(), NotificationRecordEntity::getRecipient, recipient));
    }
}
