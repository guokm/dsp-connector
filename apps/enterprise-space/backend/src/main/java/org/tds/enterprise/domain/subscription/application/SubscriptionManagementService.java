package org.tds.enterprise.domain.subscription.application;

import java.util.ArrayList;
import org.springframework.stereotype.Service;
import org.tds.enterprise.domain.applicationform.infrastructure.persistence.repository.ApplicationFormRepository;
import org.tds.enterprise.domain.audit.application.AuditTrailService;
import org.tds.enterprise.domain.subscription.contract.dto.CallbackRetryDTO;
import org.tds.enterprise.domain.subscription.contract.dto.SubscriptionEndpointSaveDTO;
import org.tds.enterprise.domain.subscription.contract.dto.SubscriptionTaskSaveDTO;
import org.tds.enterprise.domain.subscription.contract.vo.SubscriptionCallbackLogVO;
import org.tds.enterprise.domain.subscription.infrastructure.persistence.repository.SubscriptionRepository;
import org.tds.enterprise.foundation.api.PageResult;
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
    private final SubscriptionCallbackDispatcher subscriptionCallbackDispatcher;

    public SubscriptionManagementService(
            SubscriptionRepository subscriptionRepository,
            ApplicationFormRepository applicationFormRepository,
            AuditTrailService auditTrailService,
            SubscriptionCallbackDispatcher subscriptionCallbackDispatcher) {
        this.subscriptionRepository = subscriptionRepository;
        this.applicationFormRepository = applicationFormRepository;
        this.auditTrailService = auditTrailService;
        this.subscriptionCallbackDispatcher = subscriptionCallbackDispatcher;
    }

    public Object listTasks(PageQueryDTO queryDTO) {
        return subscriptionRepository.pageTasks(queryDTO, requireAuthenticated());
    }

    public Object saveTask(SubscriptionTaskSaveDTO command) {
        var context = requireAuthenticated();
        var task = subscriptionRepository.saveTask(command, context.displayName(), context);
        auditTrailService.recordOperation("SUBSCRIPTION", task.subscriptionTaskId(), "创建订阅任务", context.displayName(), "SUCCESS", "订阅任务已创建");
        return task;
    }

    public SubscriptionCallbackLogVO executeNow(String subscriptionTaskId) {
        var context = requireAuthenticated();
        if (subscriptionRepository.findTaskEntity(subscriptionTaskId, context) == null) {
            throw new org.tds.enterprise.foundation.exception.BusinessException("未找到订阅任务");
        }
        var log = subscriptionCallbackDispatcher.executeNow(subscriptionTaskId);
        auditTrailService.recordOperation("SUBSCRIPTION", subscriptionTaskId, "立即执行订阅", context.displayName(), "SUCCESS", "订阅任务已立即执行");
        return log;
    }

    public Object pause(String subscriptionTaskId) {
        var context = requireAuthenticated();
        var task = subscriptionRepository.updateStatus(subscriptionTaskId, "PAUSED", context);
        auditTrailService.recordOperation("SUBSCRIPTION", subscriptionTaskId, "暂停订阅", context.displayName(), "SUCCESS", "订阅任务已暂停");
        return task;
    }

    public Object resume(String subscriptionTaskId) {
        var context = requireAuthenticated();
        var task = subscriptionRepository.updateStatus(subscriptionTaskId, "RUNNING", context);
        auditTrailService.recordOperation("SUBSCRIPTION", subscriptionTaskId, "恢复订阅", context.displayName(), "SUCCESS", "订阅任务已恢复");
        return task;
    }

    public PageResult<SubscriptionCallbackLogVO> listCallbackLogs(PageQueryDTO queryDTO) {
        return subscriptionRepository.pageCallbackLogs(queryDTO, requireAuthenticated());
    }

    public SubscriptionCallbackLogVO retryCallback(CallbackRetryDTO command) {
        var context = requireAuthenticated();
        if (subscriptionRepository.findCallbackLogEntity(command.callbackLogId(), context) == null) {
            throw new org.tds.enterprise.foundation.exception.BusinessException("未找到回调日志");
        }
        var result = subscriptionCallbackDispatcher.retryCallback(command.callbackLogId());
        auditTrailService.recordOperation("SUBSCRIPTION", command.callbackLogId(), "回调重试", context.displayName(), "SUCCESS", "回调已重试");
        return result;
    }

    public Object listUsageRecords() {
        var context = requireAuthenticated();
        var records = new ArrayList<>(applicationFormRepository.listUsageRecords(context));
        records.addAll(subscriptionRepository.listSubscriptionUsageRecords(context));
        return records;
    }

    public Object listEndpoints(PageQueryDTO queryDTO) {
        return subscriptionRepository.pageEndpoints(queryDTO, requireAuthenticated());
    }

    public Object saveEndpoint(SubscriptionEndpointSaveDTO command) {
        var context = requireAuthenticated();
        var endpoint = subscriptionRepository.saveEndpoint(command, context.displayName(), context);
        auditTrailService.recordOperation("SUBSCRIPTION_ENDPOINT", endpoint.endpointId(), "创建回调端点", context.displayName(), "SUCCESS", "回调端点已创建");
        return endpoint;
    }

    public Object updateEndpoint(SubscriptionEndpointSaveDTO command) {
        var context = requireAuthenticated();
        var endpoint = subscriptionRepository.updateEndpoint(command, context);
        auditTrailService.recordOperation("SUBSCRIPTION_ENDPOINT", endpoint.endpointId(), "更新回调端点", context.displayName(), "SUCCESS", "回调端点已更新");
        return endpoint;
    }

    public void deleteEndpoint(String endpointId) {
        var context = requireAuthenticated();
        subscriptionRepository.deleteEndpoint(endpointId, context);
        auditTrailService.recordOperation("SUBSCRIPTION_ENDPOINT", endpointId, "删除回调端点", context.displayName(), "SUCCESS", "回调端点已删除");
    }

    private org.tds.enterprise.foundation.tenant.TenantContext requireAuthenticated() {
        var context = TenantContextHolder.getOrDefault();
        if (!context.authenticated()) {
            throw new UnauthorizedException("当前会话已失效，请重新登录");
        }
        return context;
    }
}
