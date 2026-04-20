package org.tds.enterprise.domain.catalog.application;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.tds.enterprise.domain.audit.application.AuditTrailService;
import org.tds.enterprise.domain.catalog.contract.dto.CatalogExecutionGovernanceDTO;
import org.tds.enterprise.domain.catalog.contract.dto.CatalogGovernanceActionDTO;
import org.tds.enterprise.domain.catalog.contract.dto.CatalogTemplateSaveDTO;
import org.tds.enterprise.domain.catalog.contract.vo.CatalogTemplateVO;
import org.tds.enterprise.domain.catalog.infrastructure.persistence.repository.CatalogRepository;
import org.tds.enterprise.foundation.contract.dto.PageQueryDTO;
import org.tds.enterprise.foundation.exception.UnauthorizedException;
import org.tds.enterprise.foundation.tenant.TenantContextHolder;

/**
 * 目录治理应用服务。
 */
@Service
public class CatalogGovernanceService {
    private final CatalogRepository catalogRepository;
    private final AuditTrailService auditTrailService;

    public CatalogGovernanceService(CatalogRepository catalogRepository, AuditTrailService auditTrailService) {
        this.catalogRepository = catalogRepository;
        this.auditTrailService = auditTrailService;
    }

    /**
     * 冻结资产：保留目录可见性，但暂停新的申请和发布动作。
     */
    @Transactional
    public Object freeze(CatalogGovernanceActionDTO command) {
        var context = requireAuthenticated();
        var result = catalogRepository.updateGovernanceStatus(
                command.assetId(),
                "冻结资产",
                "FROZEN",
                "CLOSED",
                command.reason(),
                context.displayName());
        auditTrailService.recordOperation("CATALOG_GOVERNANCE", command.assetId(), "冻结资产", context.displayName(), "SUCCESS", command.reason());
        return result;
    }

    /**
     * 下线资产：从普通目录查询中隐藏，保留治理记录便于审计追踪。
     */
    @Transactional
    public Object offline(CatalogGovernanceActionDTO command) {
        var context = requireAuthenticated();
        var result = catalogRepository.updateGovernanceStatus(
                command.assetId(),
                "下线资产",
                "OFFLINE",
                "CLOSED",
                command.reason(),
                context.displayName());
        auditTrailService.recordOperation("CATALOG_GOVERNANCE", command.assetId(), "下线资产", context.displayName(), "SUCCESS", command.reason());
        return result;
    }

    /**
     * 恢复资产：重新开放申请，适合冻结或下线后的人工恢复。
     */
    @Transactional
    public Object restore(CatalogGovernanceActionDTO command) {
        var context = requireAuthenticated();
        var result = catalogRepository.updateGovernanceStatus(
                command.assetId(),
                "恢复资产",
                "ACTIVE",
                "OPEN",
                command.reason(),
                context.displayName());
        auditTrailService.recordOperation("CATALOG_GOVERNANCE", command.assetId(), "恢复资产", context.displayName(), "SUCCESS", command.reason());
        return result;
    }

    public Object listRecords(PageQueryDTO queryDTO) {
        requireAuthenticated();
        return catalogRepository.pageGovernanceRecords(queryDTO);
    }

    @Transactional
    public Object updateExecutionGovernance(CatalogExecutionGovernanceDTO command) {
        var context = requireAuthenticated();
        var result = catalogRepository.updateExecutionGovernance(
                command.assetId(),
                command.maskingStrategy(),
                command.watermarkEnabled(),
                command.lineageSummary(),
                command.qualityRuleSummary(),
                command.reason(),
                context.displayName());
        auditTrailService.recordOperation("CATALOG_EXECUTION_GOVERNANCE", command.assetId(), "更新执行治理规则", context.displayName(), "SUCCESS", command.reason());
        return result;
    }

    @Transactional
    public Object runQualityCheck(String assetId) {
        var context = requireAuthenticated();
        var result = catalogRepository.runQualityCheck(assetId, context.displayName());
        auditTrailService.recordOperation("CATALOG_QUALITY_CHECK", assetId, "执行质量检查", context.displayName(), "SUCCESS", "质量检查已完成");
        return result;
    }

    public Object listTemplates(PageQueryDTO queryDTO) {
        requireAuthenticated();
        return catalogRepository.pageTemplates(queryDTO);
    }

    @Transactional
    public CatalogTemplateVO saveTemplate(CatalogTemplateSaveDTO command) {
        var context = requireAuthenticated();
        var result = catalogRepository.saveTemplate(command, context.displayName());
        auditTrailService.recordOperation("CATALOG_TEMPLATE", result.templateId(), "保存策略合同模板", context.displayName(), "SUCCESS", result.templateName());
        return result;
    }

    @Transactional
    public CatalogTemplateVO enableTemplate(String templateId) {
        var context = requireAuthenticated();
        var result = catalogRepository.updateTemplateStatus(templateId, "ENABLED");
        auditTrailService.recordOperation("CATALOG_TEMPLATE", templateId, "启用策略合同模板", context.displayName(), "SUCCESS", result.templateName());
        return result;
    }

    @Transactional
    public CatalogTemplateVO disableTemplate(String templateId) {
        var context = requireAuthenticated();
        var result = catalogRepository.updateTemplateStatus(templateId, "DISABLED");
        auditTrailService.recordOperation("CATALOG_TEMPLATE", templateId, "停用策略合同模板", context.displayName(), "SUCCESS", result.templateName());
        return result;
    }

    private org.tds.enterprise.foundation.tenant.TenantContext requireAuthenticated() {
        var context = TenantContextHolder.getOrDefault();
        if (!context.authenticated()) {
            throw new UnauthorizedException("当前会话已失效，请重新登录");
        }
        return context;
    }
}
