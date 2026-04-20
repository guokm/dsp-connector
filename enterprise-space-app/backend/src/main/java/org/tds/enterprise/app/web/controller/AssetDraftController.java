package org.tds.enterprise.app.web.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.tds.enterprise.domain.asset.application.AssetManagementService;
import org.tds.enterprise.domain.asset.contract.dto.AssetDraftFieldSaveDTO;
import org.tds.enterprise.domain.asset.contract.dto.AssetDraftSaveDTO;
import org.tds.enterprise.domain.asset.contract.dto.AssetDraftSubmitDTO;
import org.tds.enterprise.domain.asset.contract.dto.CatalogSyncDTO;
import org.tds.enterprise.foundation.api.ApiResponse;
import org.tds.enterprise.foundation.contract.dto.PageQueryDTO;

/**
 * 资产草稿接口。
 */
@RestController
@RequestMapping("/api/enterprise-space/asset-draft")
@Tag(name = "资产草稿", description = "资产草稿和目录同步接口")
public class AssetDraftController {
    private final AssetManagementService assetManagementService;

    public AssetDraftController(AssetManagementService assetManagementService) {
        this.assetManagementService = assetManagementService;
    }

    @PostMapping("/list")
    @Operation(summary = "分页查询资产草稿")
    public ApiResponse<?> list(@RequestBody(required = false) PageQueryDTO queryDTO) {
        return ApiResponse.success(assetManagementService.listDrafts(queryDTO));
    }

    @PostMapping("/save")
    @Operation(summary = "新增资产草稿")
    public ApiResponse<?> save(@Valid @RequestBody AssetDraftSaveDTO command) {
        return ApiResponse.success(assetManagementService.saveDraft(command));
    }

    @PutMapping("/update")
    @Operation(summary = "更新资产草稿")
    public ApiResponse<?> update(@Valid @RequestBody AssetDraftSaveDTO command) {
        return ApiResponse.success(assetManagementService.updateDraft(command));
    }

    @DeleteMapping("/delete")
    @Operation(summary = "删除资产草稿")
    public ApiResponse<Void> delete(@RequestParam String draftId) {
        assetManagementService.deleteDraft(draftId);
        return ApiResponse.success(null);
    }

    @GetMapping("/field/list")
    @Operation(summary = "查询草稿字段列表")
    public ApiResponse<?> listFields(@RequestParam String draftId) {
        return ApiResponse.success(assetManagementService.listDraftFields(draftId));
    }

    @PostMapping("/field/save")
    @Operation(summary = "新增草稿字段")
    public ApiResponse<?> saveField(@Valid @RequestBody AssetDraftFieldSaveDTO command) {
        return ApiResponse.success(assetManagementService.saveDraftField(command));
    }

    @PutMapping("/field/update")
    @Operation(summary = "更新草稿字段")
    public ApiResponse<?> updateField(@Valid @RequestBody AssetDraftFieldSaveDTO command) {
        return ApiResponse.success(assetManagementService.updateDraftField(command));
    }

    @DeleteMapping("/field/delete")
    @Operation(summary = "删除草稿字段")
    public ApiResponse<Void> deleteField(@RequestParam String fieldId) {
        assetManagementService.deleteDraftField(fieldId);
        return ApiResponse.success(null);
    }

    @PostMapping("/submitPublish")
    @Operation(summary = "提交资产发布")
    public ApiResponse<?> submitPublish(@Valid @RequestBody AssetDraftSubmitDTO command) {
        return ApiResponse.success(assetManagementService.submitPublish(command));
    }

    @PostMapping("/syncCatalog")
    @Operation(summary = "同步业务目录")
    public ApiResponse<?> syncCatalog(@RequestBody(required = false) CatalogSyncDTO command) {
        return ApiResponse.success(assetManagementService.syncCatalog(command));
    }
}
