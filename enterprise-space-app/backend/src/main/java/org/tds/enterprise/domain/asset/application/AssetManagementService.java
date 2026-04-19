package org.tds.enterprise.domain.asset.application;

import org.springframework.stereotype.Service;
import org.tds.enterprise.domain.asset.contract.dto.AssetDraftSaveDTO;
import org.tds.enterprise.domain.asset.contract.dto.AssetDraftSubmitDTO;
import org.tds.enterprise.domain.asset.contract.dto.CatalogSyncDTO;
import org.tds.enterprise.domain.asset.infrastructure.persistence.repository.AssetRepository;
import org.tds.enterprise.domain.audit.application.AuditTrailService;
import org.tds.enterprise.domain.portal.infrastructure.persistence.repository.PortalRepository;
import org.tds.enterprise.domain.workflow.infrastructure.persistence.repository.WorkflowRepository;
import org.tds.enterprise.foundation.contract.dto.PageQueryDTO;
import org.tds.enterprise.foundation.exception.BusinessException;
import org.tds.enterprise.foundation.exception.UnauthorizedException;
import org.tds.enterprise.foundation.tenant.TenantContextHolder;

/**
 * 资产与目录管理服务。
 */
@Service
public class AssetManagementService {
    private final AssetRepository assetRepository;
    private final PortalRepository portalRepository;
    private final WorkflowRepository workflowRepository;
    private final AuditTrailService auditTrailService;

    public AssetManagementService(
            AssetRepository assetRepository,
            PortalRepository portalRepository,
            WorkflowRepository workflowRepository,
            AuditTrailService auditTrailService) {
        this.assetRepository = assetRepository;
        this.portalRepository = portalRepository;
        this.workflowRepository = workflowRepository;
        this.auditTrailService = auditTrailService;
    }

    public Object listDrafts(PageQueryDTO queryDTO) {
        return assetRepository.pageDrafts(queryDTO);
    }

    public Object saveDraft(AssetDraftSaveDTO command) {
        var context = requireAuthenticated();
        var draft = assetRepository.saveDraft(command, context.displayName());
        auditTrailService.recordOperation("ASSET_DRAFT", draft.draftId(), "保存资产草稿", context.displayName(), "SUCCESS", "资产草稿已保存");
        return draft;
    }

    public Object updateDraft(AssetDraftSaveDTO command) {
        var context = requireAuthenticated();
        var draft = assetRepository.updateDraft(command);
        auditTrailService.recordOperation("ASSET_DRAFT", draft.draftId(), "更新资产草稿", context.displayName(), "SUCCESS", "资产草稿已更新");
        return draft;
    }

    public void deleteDraft(String draftId) {
        var context = requireAuthenticated();
        assetRepository.deleteDraft(draftId);
        auditTrailService.recordOperation("ASSET_DRAFT", draftId, "删除资产草稿", context.displayName(), "SUCCESS", "资产草稿已删除");
    }

    public Object submitPublish(AssetDraftSubmitDTO command) {
        var context = requireAuthenticated();
        var draft = assetRepository.findDraftEntity(command.draftId());
        if (draft == null) {
            throw new BusinessException("未找到待提交的资产草稿");
        }
        var publishOrder = portalRepository.createPublishOrder(draft.getAssetName(), context.displayName());
        assetRepository.markDraftPublished(draft.getDraftId());
        assetRepository.savePublishSnapshot(publishOrder.publishOrderNo(), "{\"draftId\":\"%s\",\"assetName\":\"%s\"}".formatted(draft.getDraftId(), draft.getAssetName()));
        workflowRepository.createInstance("ASSET_PUBLISH", publishOrder.publishOrderNo(), "WF-ASSET-PUBLISH", "资产发布审批", context.displayName());
        auditTrailService.recordOperation("ASSET_PUBLISH", publishOrder.publishOrderNo(), "提交发布单", context.displayName(), "SUCCESS", "资产发布单已进入审批");
        auditTrailService.notifyUser("平台管理员", "新的资产发布审批", "发布单 %s 已进入资产发布审批。".formatted(publishOrder.publishOrderNo()));
        return publishOrder;
    }

    public Object syncCatalog(CatalogSyncDTO command) {
        var context = requireAuthenticated();
        var syncType = command == null || command.syncType() == null || command.syncType().isBlank() ? "INCREMENT" : command.syncType();
        var record = assetRepository.recordCatalogSync(syncType, "SUCCESS", "业务目录同步已完成");
        auditTrailService.recordOperation("CATALOG_SYNC", record.syncId(), "同步目录", context.displayName(), "SUCCESS", "目录缓存同步完成");
        return record;
    }

    public void withdrawPublish(String publishOrderNo) {
        var context = requireAuthenticated();
        portalRepository.updatePublishOrderStatus(publishOrderNo, "已撤回", "已撤回");
        auditTrailService.recordOperation("ASSET_PUBLISH", publishOrderNo, "撤回发布单", context.displayName(), "SUCCESS", "发布单已撤回");
    }

    public Object republish(String publishOrderNo) {
        var context = requireAuthenticated();
        var order = portalRepository.findPublishOrderEntity(publishOrderNo);
        if (order == null) {
            throw new BusinessException("未找到待重发的发布单");
        }
        portalRepository.updatePublishOrderStatus(publishOrderNo, "审批中", "未发布");
        workflowRepository.createTask(publishOrderNo, order.getAssetName(), "资产发布审批", "平台管理员", "中");
        workflowRepository.createInstance("ASSET_PUBLISH", publishOrderNo, "WF-ASSET-PUBLISH", "资产发布审批", context.displayName());
        auditTrailService.recordOperation("ASSET_PUBLISH", publishOrderNo, "重新发起发布", context.displayName(), "SUCCESS", "发布单已重新进入审批");
        return portalRepository.pagePublishOrders(1, 10).records().stream()
                .filter(item -> publishOrderNo.equals(item.publishOrderNo()))
                .findFirst()
                .orElse(null);
    }

    private org.tds.enterprise.foundation.tenant.TenantContext requireAuthenticated() {
        var context = TenantContextHolder.getOrDefault();
        if (!context.authenticated()) {
            throw new UnauthorizedException("当前会话已失效，请重新登录");
        }
        return context;
    }
}
