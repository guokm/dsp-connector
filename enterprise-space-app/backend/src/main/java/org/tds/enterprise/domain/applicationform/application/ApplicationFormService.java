package org.tds.enterprise.domain.applicationform.application;

import org.springframework.stereotype.Service;
import org.tds.enterprise.domain.applicationform.contract.dto.ApplicationAttachmentSaveDTO;
import org.tds.enterprise.domain.applicationform.contract.dto.ApplicationItemSaveDTO;
import org.tds.enterprise.domain.applicationform.contract.vo.ApplicationDetailVO;
import org.tds.enterprise.domain.applicationform.infrastructure.persistence.repository.ApplicationFormRepository;
import org.tds.enterprise.domain.audit.application.AuditTrailService;
import org.tds.enterprise.domain.portal.infrastructure.persistence.repository.PortalRepository;
import org.tds.enterprise.foundation.exception.BusinessException;
import org.tds.enterprise.foundation.exception.UnauthorizedException;
import org.tds.enterprise.foundation.tenant.TenantContextHolder;

/**
 * 申请详情服务。
 */
@Service
public class ApplicationFormService {
    private final PortalRepository portalRepository;
    private final ApplicationFormRepository applicationFormRepository;
    private final AuditTrailService auditTrailService;

    public ApplicationFormService(
            PortalRepository portalRepository,
            ApplicationFormRepository applicationFormRepository,
            AuditTrailService auditTrailService) {
        this.portalRepository = portalRepository;
        this.applicationFormRepository = applicationFormRepository;
        this.auditTrailService = auditTrailService;
    }

    public ApplicationDetailVO getDetail(String applicationOrderNo) {
        var context = requireAuthenticated();
        var order = portalRepository.findApplicationOrderEntity(applicationOrderNo, context);
        if (order == null) {
            throw new BusinessException("未找到申请单详情");
        }
        return new ApplicationDetailVO(
                order.getApplicationOrderNo(),
                order.getAssetId(),
                order.getAssetName(),
                order.getApplicant(),
                order.getApprovalStatus(),
                order.getExecutionStatus(),
                order.getExecutionType(),
                order.getNegotiationId(),
                order.getContractId(),
                order.getTransferId(),
                order.getSubscriptionTaskId(),
                order.getSubscriptionEndpointId(),
                order.getSubscriptionScheduleExpression(),
                order.getApprovalTicket(),
                order.getUseStartDate() == null ? "-" : order.getUseStartDate().toString(),
                order.getUseEndDate() == null ? "-" : order.getUseEndDate().toString(),
                order.getDataScope(),
                order.getExecutionMessage(),
                order.getTrustedCredentialId(),
                order.getStsGrantId(),
                order.getTrustStatus(),
                order.getUpdatedAt() == null ? "-" : order.getUpdatedAt().toString(),
                applicationFormRepository.listItems(applicationOrderNo),
                applicationFormRepository.listAttachments(applicationOrderNo),
                applicationFormRepository.listExecutions(applicationOrderNo));
    }

    public Object saveItem(ApplicationItemSaveDTO command) {
        var context = requireAuthenticated();
        var item = applicationFormRepository.saveItem(command);
        auditTrailService.recordOperation("DATA_APPLICATION", command.applicationOrderNo(), "新增申请项", context.displayName(), "SUCCESS", "申请项已新增");
        return item;
    }

    public Object updateItem(ApplicationItemSaveDTO command) {
        var context = requireAuthenticated();
        var item = applicationFormRepository.updateItem(command);
        auditTrailService.recordOperation("DATA_APPLICATION", command.applicationOrderNo(), "更新申请项", context.displayName(), "SUCCESS", "申请项已更新");
        return item;
    }

    public void deleteItem(String itemId) {
        var context = requireAuthenticated();
        applicationFormRepository.deleteItem(itemId);
        auditTrailService.recordOperation("DATA_APPLICATION", itemId, "删除申请项", context.displayName(), "SUCCESS", "申请项已删除");
    }

    public Object saveAttachment(ApplicationAttachmentSaveDTO command) {
        var context = requireAuthenticated();
        var attachment = applicationFormRepository.saveAttachment(command, context.displayName());
        auditTrailService.recordOperation("DATA_APPLICATION", command.applicationOrderNo(), "新增申请附件", context.displayName(), "SUCCESS", "申请附件已新增");
        return attachment;
    }

    public Object updateAttachment(ApplicationAttachmentSaveDTO command) {
        var context = requireAuthenticated();
        var attachment = applicationFormRepository.updateAttachment(command, context.displayName());
        auditTrailService.recordOperation("DATA_APPLICATION", command.applicationOrderNo(), "更新申请附件", context.displayName(), "SUCCESS", "申请附件已更新");
        return attachment;
    }

    public void deleteAttachment(String attachmentId) {
        var context = requireAuthenticated();
        applicationFormRepository.deleteAttachment(attachmentId);
        auditTrailService.recordOperation("DATA_APPLICATION", attachmentId, "删除申请附件", context.displayName(), "SUCCESS", "申请附件已删除");
    }

    private org.tds.enterprise.foundation.tenant.TenantContext requireAuthenticated() {
        var context = TenantContextHolder.getOrDefault();
        if (!context.authenticated()) {
            throw new UnauthorizedException("当前会话已失效，请重新登录");
        }
        return context;
    }
}
