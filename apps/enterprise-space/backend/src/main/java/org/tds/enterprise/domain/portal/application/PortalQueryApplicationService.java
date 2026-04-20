package org.tds.enterprise.domain.portal.application;

import org.springframework.stereotype.Service;
import org.tds.enterprise.domain.portal.contract.dto.PortalPageQueryDTO;
import org.tds.enterprise.domain.portal.contract.vo.ApplicationOrderSummaryVO;
import org.tds.enterprise.domain.portal.contract.vo.AssetPublishSummaryVO;
import org.tds.enterprise.domain.portal.contract.vo.WorkflowTaskSummaryVO;
import org.tds.enterprise.domain.portal.infrastructure.persistence.repository.PortalRepository;
import org.tds.enterprise.foundation.api.PageResult;
import org.tds.enterprise.foundation.exception.UnauthorizedException;
import org.tds.enterprise.foundation.tenant.TenantContextHolder;

/**
 * 门户列表查询服务。
 */
@Service
public class PortalQueryApplicationService {
    private final PortalRepository portalRepository;

    public PortalQueryApplicationService(PortalRepository portalRepository) {
        this.portalRepository = portalRepository;
    }

    public PageResult<AssetPublishSummaryVO> listPublishOrders(PortalPageQueryDTO queryDTO) {
        var context = requireAuthenticated();
        return portalRepository.pagePublishOrders(normalizePageNo(queryDTO), normalizePageSize(queryDTO), context);
    }

    public PageResult<ApplicationOrderSummaryVO> listApplications(PortalPageQueryDTO queryDTO) {
        var context = requireAuthenticated();
        return portalRepository.pageApplications(normalizePageNo(queryDTO), normalizePageSize(queryDTO), context);
    }

    public PageResult<WorkflowTaskSummaryVO> listTodoTasks(PortalPageQueryDTO queryDTO) {
        var context = requireAuthenticated();
        return portalRepository.pageTodoTasks(normalizePageNo(queryDTO), normalizePageSize(queryDTO), context.displayName(), context);
    }

    private org.tds.enterprise.foundation.tenant.TenantContext requireAuthenticated() {
        var context = TenantContextHolder.getOrDefault();
        if (!context.authenticated()) {
            throw new UnauthorizedException("当前会话已失效，请重新登录");
        }
        return context;
    }

    private int normalizePageNo(PortalPageQueryDTO queryDTO) {
        if (queryDTO == null || queryDTO.pageNo() == null || queryDTO.pageNo() <= 0) {
            return 1;
        }
        return queryDTO.pageNo();
    }

    private int normalizePageSize(PortalPageQueryDTO queryDTO) {
        if (queryDTO == null || queryDTO.pageSize() == null || queryDTO.pageSize() <= 0) {
            return 10;
        }
        return queryDTO.pageSize();
    }
}
