package org.tds.enterprise.domain.subscription.application;

import java.util.ArrayList;
import org.springframework.stereotype.Service;
import org.tds.enterprise.domain.applicationform.infrastructure.persistence.repository.ApplicationFormRepository;
import org.tds.enterprise.domain.audit.application.AuditTrailService;
import org.tds.enterprise.domain.subscription.contract.dto.CallbackRetryDTO;
import org.tds.enterprise.domain.subscription.contract.dto.SubscriptionTaskSaveDTO;
import org.tds.enterprise.domain.subscription.infrastructure.persistence.repository.SubscriptionRepository;
import org.tds.enterprise.foundation.contract.dto.PageQueryDTO;
import org.tds.enterprise.foundation.exception.UnauthorizedException;
import org.tds.enterprise.foundation.tenant.TenantContextHolder;

/**
 * 订阅与使用记录服务。
 */
@Service
public class SubscriptionManagementService {
    private final SubscriptionRepository subscriptionRepository;
    private final ApplicationFormRepository applicationFormRepository;
    private final AuditTrailService auditTrailService;

    public SubscriptionManagementService(
            SubscriptionRepository subscriptionRepository,
            ApplicationFormRepository applicationFormRepository,
            AuditTrailService auditTrailService) {
        this.subscriptionRepository = subscriptionRepository;
        this.applicationFormRepository = applicationFormRepository;
        this.auditTrailService = auditTrailService;
    }

    public Object listTasks(PageQueryDTO queryDTO) {
        return subscriptionRepository.pageTasks(queryDTO);
    }

    public Object saveTask(SubscriptionTaskSaveDTO command) {
        var context = requireAuthenticated();
        var task = subscriptionRepository.saveTask(command, context.displayName());
        auditTrailService.recordOperation("SUBSCRIPTION", task.subscriptionTaskId(), "创建订阅任务", context.displayName(), "SUCCESS", "订阅任务已创建");
        return task;
    }

    public Object executeNow(String subscriptionTaskId) {
        var context = requireAuthenticated();
        var log = subscriptionRepository.executeNow(subscriptionTaskId);
        auditTrailService.recordOperation("SUBSCRIPTION", subscriptionTaskId, "立即执行订阅", context.displayName(), "SUCCESS", "订阅任务已立即执行");
        return log;
    }

    public Object pause(String subscriptionTaskId) {
        var context = requireAuthenticated();
        var task = subscriptionRepository.updateStatus(subscriptionTaskId, "PAUSED");
        auditTrailService.recordOperation("SUBSCRIPTION", subscriptionTaskId, "暂停订阅", context.displayName(), "SUCCESS", "订阅任务已暂停");
        return task;
    }

    public Object resume(String subscriptionTaskId) {
        var context = requireAuthenticated();
        var task = subscriptionRepository.updateStatus(subscriptionTaskId, "RUNNING");
        auditTrailService.recordOperation("SUBSCRIPTION", subscriptionTaskId, "恢复订阅", context.displayName(), "SUCCESS", "订阅任务已恢复");
        return task;
    }

    public Object listCallbackLogs(PageQueryDTO queryDTO) {
        return subscriptionRepository.pageCallbackLogs(queryDTO);
    }

    public Object retryCallback(CallbackRetryDTO command) {
        var context = requireAuthenticated();
        var result = subscriptionRepository.retryCallback(command.callbackLogId());
        auditTrailService.recordOperation("SUBSCRIPTION", command.callbackLogId(), "回调重试", context.displayName(), "SUCCESS", "回调已重试");
        return result;
    }

    public Object listUsageRecords() {
        var records = new ArrayList<>(applicationFormRepository.listUsageRecords());
        records.addAll(subscriptionRepository.listSubscriptionUsageRecords());
        return records;
    }

    private org.tds.enterprise.foundation.tenant.TenantContext requireAuthenticated() {
        var context = TenantContextHolder.getOrDefault();
        if (!context.authenticated()) {
            throw new UnauthorizedException("当前会话已失效，请重新登录");
        }
        return context;
    }
}
