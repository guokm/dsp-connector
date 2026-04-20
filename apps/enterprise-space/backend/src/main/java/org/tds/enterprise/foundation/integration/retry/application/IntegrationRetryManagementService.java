package org.tds.enterprise.foundation.integration.retry.application;

import org.springframework.stereotype.Service;
import org.tds.enterprise.foundation.contract.dto.PageQueryDTO;
import org.tds.enterprise.foundation.exception.UnauthorizedException;
import org.tds.enterprise.foundation.integration.retry.IntegrationRetryScheduler;
import org.tds.enterprise.foundation.integration.retry.persistence.repository.IntegrationRetryTaskRepository;
import org.tds.enterprise.foundation.tenant.TenantContextHolder;

/**
 * 集成补偿任务管理服务。
 */
@Service
public class IntegrationRetryManagementService {
    private final IntegrationRetryTaskRepository integrationRetryTaskRepository;
    private final IntegrationRetryScheduler integrationRetryScheduler;

    public IntegrationRetryManagementService(
            IntegrationRetryTaskRepository integrationRetryTaskRepository,
            IntegrationRetryScheduler integrationRetryScheduler) {
        this.integrationRetryTaskRepository = integrationRetryTaskRepository;
        this.integrationRetryScheduler = integrationRetryScheduler;
    }

    public Object list(PageQueryDTO queryDTO) {
        requireAuthenticated();
        return integrationRetryTaskRepository.page(queryDTO);
    }

    public Object retryNow(String retryTaskId) {
        requireAuthenticated();
        integrationRetryTaskRepository.rescheduleNow(retryTaskId);
        integrationRetryScheduler.processNow(retryTaskId);
        return integrationRetryTaskRepository.findVOByRetryTaskId(retryTaskId);
    }

    private void requireAuthenticated() {
        if (!TenantContextHolder.getOrDefault().authenticated()) {
            throw new UnauthorizedException("当前会话已失效，请重新登录");
        }
    }
}
