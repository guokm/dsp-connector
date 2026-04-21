package org.tds.enterprise.domain.portal.application;

import org.springframework.stereotype.Service;
import org.tds.enterprise.domain.catalog.infrastructure.persistence.repository.CatalogRepository;
import org.tds.enterprise.domain.applicationform.infrastructure.persistence.repository.ApplicationFormRepository;
import org.tds.enterprise.domain.audit.application.AuditTrailService;
import org.tds.enterprise.domain.portal.contract.dto.CreateApplicationOrderDTO;
import org.tds.enterprise.domain.portal.contract.dto.CreateAssetPublishOrderDTO;
import org.tds.enterprise.domain.portal.contract.vo.ApplicationOrderSummaryVO;
import org.tds.enterprise.domain.portal.contract.vo.AssetPublishSummaryVO;
import org.tds.enterprise.domain.portal.infrastructure.persistence.repository.PortalRepository;
import org.tds.enterprise.domain.trust.application.TrustAccessGuardService;
import org.tds.enterprise.foundation.exception.BusinessException;
import org.tds.enterprise.domain.workflow.infrastructure.persistence.repository.WorkflowRepository;
import org.tds.enterprise.foundation.exception.UnauthorizedException;
import org.tds.enterprise.foundation.tenant.TenantContextHolder;

/**
 * 门户业务命令服务。
 */
@Service
public class PortalCommandApplicationService {
    private final PortalRepository portalRepository;
    private final WorkflowRepository workflowRepository;
    private final CatalogRepository catalogRepository;
    private final ApplicationFormRepository applicationFormRepository;
    private final AuditTrailService auditTrailService;
    private final TrustAccessGuardService trustAccessGuardService;

    public PortalCommandApplicationService(
            PortalRepository portalRepository,
            WorkflowRepository workflowRepository,
            CatalogRepository catalogRepository,
            ApplicationFormRepository applicationFormRepository,
            AuditTrailService auditTrailService,
            TrustAccessGuardService trustAccessGuardService) {
        this.portalRepository = portalRepository;
        this.workflowRepository = workflowRepository;
        this.catalogRepository = catalogRepository;
        this.applicationFormRepository = applicationFormRepository;
        this.auditTrailService = auditTrailService;
        this.trustAccessGuardService = trustAccessGuardService;
    }

    public AssetPublishSummaryVO createPublishOrder(CreateAssetPublishOrderDTO command) {
        var context = requireAuthenticatedContext();
        var result = portalRepository.createPublishOrder(
                command.assetName(),
                context.displayName(),
                context.tenantId(),
                context.orgId(),
                null,
                command.policyTemplateCode(),
                command.contractTemplateCode());
        workflowRepository.createInstance("ASSET_PUBLISH", result.publishOrderNo(), "WF-ASSET-PUBLISH", "资产发布审批", context.displayName(), context.tenantId());
        auditTrailService.recordOperation("ASSET_PUBLISH", result.publishOrderNo(), "创建发布单", context.displayName(), "SUCCESS", "资产发布单已创建");
        auditTrailService.notifyUser("平台管理员", "新的资产发布审批", "发布单 %s 已进入审批。".formatted(result.publishOrderNo()));
        return result;
    }

    public ApplicationOrderSummaryVO createApplicationOrder(CreateApplicationOrderDTO command) {
        var context = requireAuthenticatedContext();
        var catalogAsset = catalogRepository.findDetail(command.assetId());
        if (catalogAsset == null) {
            throw new BusinessException("请选择有效目录资产后再创建申请单");
        }
        if ("OFFLINE".equalsIgnoreCase(catalogAsset.governanceStatus()) || "FROZEN".equalsIgnoreCase(catalogAsset.governanceStatus())) {
            throw new BusinessException("当前目录资产已冻结或下线，不能创建申请单");
        }
        var accessGrant = trustAccessGuardService.requireCurrentUserTrustedAccess(
                context,
                "tds-application-api",
                "application:create",
                "DATA_APPLICATION",
                command.assetId());
        var result = portalRepository.createApplicationOrder(
                command.assetId(),
                catalogAsset.assetName(),
                context.displayName(),
                context.tenantId(),
                context.orgId(),
                command.executionType(),
                command.subscriptionEndpointId(),
                command.subscriptionScheduleExpression());
        if (accessGrant.required()) {
            portalRepository.updateApplicationTrustResult(
                    result.applicationOrderNo(),
                    accessGrant.credentialId(),
                    accessGrant.stsGrantId(),
                    "TRUSTED");
        }
        workflowRepository.createInstance("DATA_APPLICATION", result.applicationOrderNo(), "WF-DATA-APPLICATION", "数据运营审批", context.displayName(), context.tenantId());
        applicationFormRepository.createDefaultItem(result.applicationOrderNo(), result.assetName());
        var executionType = "SUBSCRIPTION".equalsIgnoreCase(command.executionType()) ? "SUBSCRIPTION" : "EXCHANGE";
        var pendingSummary = "SUBSCRIPTION".equals(executionType) ? "等待审批完成后创建订阅任务" : "等待审批完成后发起交换";
        applicationFormRepository.saveExecutionRecord(result.applicationOrderNo(), executionType, "PENDING", pendingSummary, null);
        auditTrailService.recordOperation("DATA_APPLICATION", result.applicationOrderNo(), "创建申请单", context.displayName(), "SUCCESS", "数据申请单已创建");
        auditTrailService.notifyUser("平台管理员", "新的申请审批待办", "申请单 %s 已进入审批。".formatted(result.applicationOrderNo()));
        return result;
    }

    private org.tds.enterprise.foundation.tenant.TenantContext requireAuthenticatedContext() {
        var context = TenantContextHolder.getOrDefault();
        if (!context.authenticated()) {
            throw new UnauthorizedException("当前会话已失效，请重新登录");
        }
        return context;
    }
}
