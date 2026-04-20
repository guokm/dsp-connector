package org.tds.enterprise.domain.workflow.application;

import org.springframework.stereotype.Service;
import org.tds.enterprise.domain.applicationform.infrastructure.persistence.repository.ApplicationFormRepository;
import org.tds.enterprise.domain.audit.application.AuditTrailService;
import org.tds.enterprise.domain.portal.infrastructure.persistence.entity.DataApplicationOrderEntity;
import org.tds.enterprise.domain.portal.infrastructure.persistence.repository.PortalRepository;
import org.tds.enterprise.domain.subscription.infrastructure.persistence.repository.SubscriptionRepository;
import org.tds.enterprise.domain.trust.application.TrustAccessGuardService;
import org.tds.enterprise.domain.workflow.contract.dto.WorkflowActionDTO;
import org.tds.enterprise.domain.workflow.infrastructure.persistence.repository.WorkflowRepository;
import org.tds.enterprise.foundation.contract.dto.PageQueryDTO;
import org.tds.enterprise.foundation.exception.BusinessException;
import org.tds.enterprise.foundation.exception.UnauthorizedException;
import org.tds.enterprise.foundation.integration.service.BusinessIntegrationOrchestrator;
import org.tds.enterprise.foundation.tenant.TenantContextHolder;

/**
 * 审批流应用服务。
 */
@Service
public class WorkflowApplicationService {
    private final WorkflowRepository workflowRepository;
    private final PortalRepository portalRepository;
    private final ApplicationFormRepository applicationFormRepository;
    private final SubscriptionRepository subscriptionRepository;
    private final AuditTrailService auditTrailService;
    private final BusinessIntegrationOrchestrator businessIntegrationOrchestrator;
    private final TrustAccessGuardService trustAccessGuardService;

    public WorkflowApplicationService(
            WorkflowRepository workflowRepository,
            PortalRepository portalRepository,
            ApplicationFormRepository applicationFormRepository,
            SubscriptionRepository subscriptionRepository,
            AuditTrailService auditTrailService,
            BusinessIntegrationOrchestrator businessIntegrationOrchestrator,
            TrustAccessGuardService trustAccessGuardService) {
        this.workflowRepository = workflowRepository;
        this.portalRepository = portalRepository;
        this.applicationFormRepository = applicationFormRepository;
        this.subscriptionRepository = subscriptionRepository;
        this.auditTrailService = auditTrailService;
        this.businessIntegrationOrchestrator = businessIntegrationOrchestrator;
        this.trustAccessGuardService = trustAccessGuardService;
    }

    public Object listInstances(PageQueryDTO queryDTO) {
        return workflowRepository.pageInstances(queryDTO, requireAuthenticated());
    }

    public Object listInitiatedInstances(PageQueryDTO queryDTO) {
        var context = requireAuthenticated();
        return workflowRepository.pageInitiatedInstances(queryDTO, context, context.displayName());
    }

    public Object listCompletedInstances(PageQueryDTO queryDTO) {
        var context = requireAuthenticated();
        return workflowRepository.pageCompletedInstances(queryDTO, context, context.displayName());
    }

    public Object getInstanceDetail(String instanceId) {
        var context = requireAuthenticated();
        var instance = workflowRepository.findInstance(instanceId);
        if (instance == null) {
            throw new BusinessException("未找到审批实例");
        }
        if (!context.roleCodes().contains("ROLE_PLATFORM_ADMIN") && !context.tenantId().equals(instance.getTenantId())) {
            throw new UnauthorizedException("暂无权限查看该审批实例");
        }
        return workflowRepository.listActions(instanceId);
    }

    public void approve(WorkflowActionDTO command) {
        var context = requireAuthenticated();
        var task = workflowRepository.findTask(command.taskId());
        if (task == null) {
            throw new BusinessException("未找到待处理任务");
        }
        var instance = ensureInstance(task.getOrderNo(), context.displayName());
        workflowRepository.saveAction(instance.getInstanceId(), task.getTaskId(), "APPROVE", context.displayName(), command.comment(), command.targetAssignee());

        if (task.getOrderNo().startsWith("PUB-")) {
            portalRepository.updatePublishOrderStatus(task.getOrderNo(), "已通过", "发布中");
            workflowRepository.deleteTask(task.getTaskId());
            workflowRepository.updateInstanceStage(instance.getInstanceId(), "完成", "APPROVED");
            var order = portalRepository.findPublishOrderEntity(task.getOrderNo());
            trustAccessGuardService.requirePartnerTrustedAccess(
                    order.getOrgId(),
                    "tds-asset-api",
                    "asset:publish",
                    "ASSET_PUBLISH",
                    order.getPublishOrderNo(),
                    context.displayName());
            var result = businessIntegrationOrchestrator.publishApprovedOrder(order, context);
            auditTrailService.recordOperation("ASSET_PUBLISH", task.getOrderNo(), "审批通过", context.displayName(), "SUCCESS", result.summary());
            auditTrailService.notifyUser(context.displayName(), "资产发布审批完成", "发布单 %s 已审批通过，%s。".formatted(task.getOrderNo(), result.summary()));
            auditTrailService.notifyUser(order.getSubmitter(), "资产发布结果更新", "发布单 %s %s。".formatted(task.getOrderNo(), result.summary()));
            return;
        }

        if ("数据运营审批".equals(task.getStage())) {
            workflowRepository.deleteTask(task.getTaskId());
            workflowRepository.createTask(
                    task.getOrderNo(),
                    task.getTenantId(),
                    task.getAssetName(),
                    "合规审批",
                    command.targetAssignee() == null || command.targetAssignee().isBlank() ? "平台管理员" : command.targetAssignee(),
                    "中");
            workflowRepository.updateInstanceStage(instance.getInstanceId(), "合规审批", "IN_PROGRESS");
            portalRepository.updateApplicationOrderStatus(task.getOrderNo(), "审批中", "未执行");
            auditTrailService.recordOperation("DATA_APPLICATION", task.getOrderNo(), "一级审批通过", context.displayName(), "SUCCESS", "申请单已流转至合规审批");
            auditTrailService.notifyUser("平台管理员", "新的合规审批待办", "申请单 %s 已流转至合规审批。".formatted(task.getOrderNo()));
            return;
        }

        workflowRepository.deleteTask(task.getTaskId());
        workflowRepository.updateInstanceStage(instance.getInstanceId(), "完成", "APPROVED");
        var order = portalRepository.findApplicationOrderEntity(task.getOrderNo());
        if (isSubscriptionOrder(order)) {
            var accessGrant = trustAccessGuardService.requirePartnerTrustedAccess(
                    order.getOrgId(),
                    "tds-subscription-api",
                    "subscription:create",
                    "DATA_APPLICATION",
                    order.getApplicationOrderNo(),
                    context.displayName());
            if (accessGrant.required()) {
                portalRepository.updateApplicationTrustResult(order.getApplicationOrderNo(), accessGrant.credentialId(), accessGrant.stsGrantId(), "TRUSTED");
            }
            var subscriptionTask = subscriptionRepository.createTaskForApprovedApplication(order, context.displayName());
            var summary = "已创建订阅任务 %s，按 %s 调度推送。".formatted(
                    subscriptionTask.getSubscriptionTaskId(),
                    subscriptionTask.getScheduleExpression());
            portalRepository.updateApplicationOrderStatus(task.getOrderNo(), "已通过", "订阅中");
            portalRepository.updateApplicationSubscriptionResult(task.getOrderNo(), "订阅中", summary, subscriptionTask.getSubscriptionTaskId());
            applicationFormRepository.updateExecutionRecord(task.getOrderNo(), "SUBSCRIPTION", "RUNNING", summary, null);
            auditTrailService.recordOperation("DATA_APPLICATION", task.getOrderNo(), "终审通过", context.displayName(), "SUCCESS", summary);
            auditTrailService.notifyUser(context.displayName(), "申请执行状态更新", "申请单 %s 已审批通过，%s".formatted(task.getOrderNo(), summary));
            auditTrailService.notifyUser(order.getApplicant(), "申请执行状态更新", "申请单 %s %s".formatted(task.getOrderNo(), summary));
            return;
        }
        portalRepository.updateApplicationOrderStatus(task.getOrderNo(), "已通过", "交换中");
        var accessGrant = trustAccessGuardService.requirePartnerTrustedAccess(
                order.getOrgId(),
                "tds-exchange-api",
                "exchange:start",
                "DATA_APPLICATION",
                order.getApplicationOrderNo(),
                context.displayName());
        if (accessGrant.required()) {
            portalRepository.updateApplicationTrustResult(order.getApplicationOrderNo(), accessGrant.credentialId(), accessGrant.stsGrantId(), "TRUSTED");
        }
        var result = businessIntegrationOrchestrator.startApprovedExchange(order, context);
        auditTrailService.recordOperation("DATA_APPLICATION", task.getOrderNo(), "终审通过", context.displayName(), "SUCCESS", result.summary());
        auditTrailService.notifyUser(context.displayName(), "申请执行状态更新", "申请单 %s 已审批通过，%s。".formatted(task.getOrderNo(), result.summary()));
        auditTrailService.notifyUser(order.getApplicant(), "申请执行状态更新", "申请单 %s %s。".formatted(task.getOrderNo(), result.summary()));
    }

    public void reject(WorkflowActionDTO command) {
        applyTerminalAction(command, "REJECT", "驳回", "未发布", "驳回", "未执行", "已驳回");
    }

    public void returnForSupplement(WorkflowActionDTO command) {
        var context = requireAuthenticated();
        var task = workflowRepository.findTask(command.taskId());
        if (task == null) {
            throw new BusinessException("未找到待处理任务");
        }
        var instance = ensureInstance(task.getOrderNo(), context.displayName());
        workflowRepository.saveAction(instance.getInstanceId(), task.getTaskId(), "RETURN_FOR_SUPPLEMENT", context.displayName(), command.comment(), command.targetAssignee());
        workflowRepository.deleteTask(task.getTaskId());
        var assignee = command.targetAssignee();
        if (assignee == null || assignee.isBlank()) {
            assignee = task.getOrderNo().startsWith("PUB-")
                    ? portalRepository.findPublishOrderEntity(task.getOrderNo()).getSubmitter()
                    : portalRepository.findApplicationOrderEntity(task.getOrderNo()).getApplicant();
        }
        workflowRepository.createTask(task.getOrderNo(), task.getTenantId(), task.getAssetName(), "补充材料", assignee, "中");
        workflowRepository.updateInstanceStage(instance.getInstanceId(), "补充材料", "IN_PROGRESS");
        if (task.getOrderNo().startsWith("PUB-")) {
            portalRepository.updatePublishOrderStatus(task.getOrderNo(), "补充材料中", "未发布");
        } else {
            portalRepository.updateApplicationOrderStatus(task.getOrderNo(), "补充材料中", "未执行");
        }
        auditTrailService.recordOperation("WORKFLOW", task.getOrderNo(), "打回补充材料", context.displayName(), "SUCCESS", "业务单据已打回补充材料");
        auditTrailService.notifyUser(assignee, "补充材料待处理", "单据 %s 已被打回补充材料。".formatted(task.getOrderNo()));
    }

    public void transfer(WorkflowActionDTO command) {
        var context = requireAuthenticated();
        var task = workflowRepository.findTask(command.taskId());
        if (task == null) {
            throw new BusinessException("未找到待处理任务");
        }
        var instance = ensureInstance(task.getOrderNo(), context.displayName());
        workflowRepository.updateTaskAssignee(task.getTaskId(), command.targetAssignee());
        workflowRepository.saveAction(instance.getInstanceId(), task.getTaskId(), "TRANSFER", context.displayName(), command.comment(), command.targetAssignee());
        auditTrailService.recordOperation("WORKFLOW", task.getOrderNo(), "转办任务", context.displayName(), "SUCCESS", "任务已转办给 " + command.targetAssignee());
        auditTrailService.notifyUser(command.targetAssignee(), "新的转办任务", "任务 %s 已转办给你。".formatted(task.getTaskId()));
    }

    public void addSign(WorkflowActionDTO command) {
        var context = requireAuthenticated();
        var task = workflowRepository.findTask(command.taskId());
        if (task == null) {
            throw new BusinessException("未找到待处理任务");
        }
        var instance = ensureInstance(task.getOrderNo(), context.displayName());
        workflowRepository.createTask(task.getOrderNo(), task.getTenantId(), task.getAssetName(), "加签审批", command.targetAssignee(), "中");
        workflowRepository.saveAction(instance.getInstanceId(), task.getTaskId(), "ADD_SIGN", context.displayName(), command.comment(), command.targetAssignee());
        auditTrailService.recordOperation("WORKFLOW", task.getOrderNo(), "加签任务", context.displayName(), "SUCCESS", "已加签给 " + command.targetAssignee());
        auditTrailService.notifyUser(command.targetAssignee(), "新的加签任务", "任务 %s 已加签给你。".formatted(task.getTaskId()));
    }

    private void applyTerminalAction(
            WorkflowActionDTO command,
            String actionType,
            String publishApprovalStatus,
            String publishStatus,
            String applicationApprovalStatus,
            String executionStatus,
            String workflowStatus) {
        var context = requireAuthenticated();
        var task = workflowRepository.findTask(command.taskId());
        if (task == null) {
            throw new BusinessException("未找到待处理任务");
        }
        var instance = ensureInstance(task.getOrderNo(), context.displayName());
        workflowRepository.saveAction(instance.getInstanceId(), task.getTaskId(), actionType, context.displayName(), command.comment(), command.targetAssignee());
        workflowRepository.deleteTask(task.getTaskId());
        workflowRepository.updateInstanceStage(instance.getInstanceId(), workflowStatus, "REJECTED");
        if (task.getOrderNo().startsWith("PUB-")) {
            portalRepository.updatePublishOrderStatus(task.getOrderNo(), publishApprovalStatus, publishStatus);
        } else {
            portalRepository.updateApplicationOrderStatus(task.getOrderNo(), applicationApprovalStatus, executionStatus);
            applicationFormRepository.updateExecutionRecord(task.getOrderNo(), "FAILED", command.comment(), command.comment());
        }
        auditTrailService.recordOperation("WORKFLOW", task.getOrderNo(), actionType, context.displayName(), "SUCCESS", "审批动作已完成");
    }

    private org.tds.enterprise.domain.workflow.infrastructure.persistence.entity.WorkflowInstanceEntity ensureInstance(String businessId, String operatorName) {
        var instance = workflowRepository.findInstanceByBusinessId(businessId);
        if (instance != null) {
            return instance;
        }
        return workflowRepository.createInstance(
                businessId.startsWith("PUB-") ? "ASSET_PUBLISH" : "DATA_APPLICATION",
                businessId,
                businessId.startsWith("PUB-") ? "WF-ASSET-PUBLISH" : "WF-DATA-APPLICATION",
                "审批中",
                operatorName,
                businessId.startsWith("PUB-")
                        ? portalRepository.findPublishOrderEntity(businessId).getTenantId()
                        : portalRepository.findApplicationOrderEntity(businessId).getTenantId());
    }

    private boolean isSubscriptionOrder(DataApplicationOrderEntity order) {
        return order != null && "SUBSCRIPTION".equalsIgnoreCase(order.getExecutionType());
    }

    private org.tds.enterprise.foundation.tenant.TenantContext requireAuthenticated() {
        var context = TenantContextHolder.getOrDefault();
        if (!context.authenticated()) {
            throw new UnauthorizedException("当前会话已失效，请重新登录");
        }
        return context;
    }
}
