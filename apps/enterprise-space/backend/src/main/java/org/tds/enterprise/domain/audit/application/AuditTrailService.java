package org.tds.enterprise.domain.audit.application;

import java.time.LocalDateTime;
import org.springframework.stereotype.Service;
import org.tds.enterprise.domain.audit.infrastructure.persistence.repository.AuditTrailRepository;
import org.tds.enterprise.foundation.api.PageResult;
import org.tds.enterprise.foundation.contract.dto.PageQueryDTO;

/**
 * 审计与通知服务。
 */
@Service
public class AuditTrailService {
    private final AuditTrailRepository auditTrailRepository;

    public AuditTrailService(AuditTrailRepository auditTrailRepository) {
        this.auditTrailRepository = auditTrailRepository;
    }

    public void recordLogin(String tenantId, String username, String userType, boolean success, String errorMessage) {
        auditTrailRepository.saveLoginAudit(tenantId, username, userType, success, null, errorMessage, null);
    }

    public void recordLogin(
            String tenantId,
            String username,
            String userType,
            boolean success,
            String failureReasonCode,
            String errorMessage,
            LocalDateTime lockedUntil) {
        auditTrailRepository.saveLoginAudit(tenantId, username, userType, success, failureReasonCode, errorMessage, lockedUntil);
    }

    public void recordOperation(
            String businessType,
            String businessId,
            String operationName,
            String operatorName,
            String resultStatus,
            String detailSummary) {
        auditTrailRepository.saveOperationAudit(businessType, businessId, operationName, operatorName, resultStatus, detailSummary);
    }

    public void notifyUser(String recipient, String title, String content) {
        auditTrailRepository.saveNotification(recipient, title, content);
    }

    public PageResult<?> listLoginAudits(PageQueryDTO queryDTO) {
        return auditTrailRepository.pageLoginAudits(queryDTO);
    }

    public PageResult<?> listOperationAudits(PageQueryDTO queryDTO) {
        return auditTrailRepository.pageOperationAudits(queryDTO);
    }

    public PageResult<?> listOperationAuditsByBusinessId(String businessId, PageQueryDTO queryDTO) {
        return auditTrailRepository.pageOperationAuditsByBusinessId(businessId, queryDTO);
    }

    public PageResult<?> listNotifications(PageQueryDTO queryDTO, String recipient) {
        return auditTrailRepository.pageNotifications(queryDTO, recipient);
    }

    public void markNotificationRead(String notificationId, String recipient) {
        auditTrailRepository.markNotificationRead(notificationId, recipient);
    }
}
