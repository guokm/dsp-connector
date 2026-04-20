package org.tds.enterprise.app.web.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.tds.enterprise.domain.catalog.application.CatalogGovernanceService;
import org.tds.enterprise.domain.catalog.contract.dto.CatalogExecutionGovernanceDTO;
import org.tds.enterprise.domain.catalog.contract.dto.CatalogGovernanceActionDTO;
import org.tds.enterprise.domain.catalog.contract.dto.CatalogTemplateSaveDTO;
import org.tds.enterprise.foundation.api.ApiResponse;
import org.tds.enterprise.foundation.contract.dto.PageQueryDTO;

/**
 * 目录治理接口。
 */
@RestController
@RequestMapping("/api/enterprise-space/catalog-governance")
@Tag(name = "目录治理", description = "资产冻结、下线、恢复和策略合同模板接口")
public class CatalogGovernanceController {
    private final CatalogGovernanceService catalogGovernanceService;

    public CatalogGovernanceController(CatalogGovernanceService catalogGovernanceService) {
        this.catalogGovernanceService = catalogGovernanceService;
    }

    @PostMapping("/freeze")
    @Operation(summary = "冻结目录资产")
    public ApiResponse<?> freeze(@Valid @RequestBody CatalogGovernanceActionDTO command) {
        return ApiResponse.success(catalogGovernanceService.freeze(command));
    }

    @PostMapping("/offline")
    @Operation(summary = "下线目录资产")
    public ApiResponse<?> offline(@Valid @RequestBody CatalogGovernanceActionDTO command) {
        return ApiResponse.success(catalogGovernanceService.offline(command));
    }

    @PostMapping("/restore")
    @Operation(summary = "恢复目录资产")
    public ApiResponse<?> restore(@Valid @RequestBody CatalogGovernanceActionDTO command) {
        return ApiResponse.success(catalogGovernanceService.restore(command));
    }

    @PostMapping("/records/list")
    @Operation(summary = "查询目录治理记录")
    public ApiResponse<?> listRecords(@RequestBody(required = false) PageQueryDTO queryDTO) {
        return ApiResponse.success(catalogGovernanceService.listRecords(queryDTO));
    }

    @PostMapping("/execution-rule/save")
    @Operation(summary = "保存数据执行治理规则")
    public ApiResponse<?> saveExecutionRule(@Valid @RequestBody CatalogExecutionGovernanceDTO command) {
        return ApiResponse.success(catalogGovernanceService.updateExecutionGovernance(command));
    }

    @PostMapping("/quality/check")
    @Operation(summary = "执行资产质量检查")
    public ApiResponse<?> runQualityCheck(@RequestParam String assetId) {
        return ApiResponse.success(catalogGovernanceService.runQualityCheck(assetId));
    }

    @PostMapping("/template/list")
    @Operation(summary = "查询策略合同模板")
    public ApiResponse<?> listTemplates(@RequestBody(required = false) PageQueryDTO queryDTO) {
        return ApiResponse.success(catalogGovernanceService.listTemplates(queryDTO));
    }

    @PostMapping("/template/save")
    @Operation(summary = "新增或更新策略合同模板")
    public ApiResponse<?> saveTemplate(@Valid @RequestBody CatalogTemplateSaveDTO command) {
        return ApiResponse.success(catalogGovernanceService.saveTemplate(command));
    }

    @PostMapping("/template/enable")
    @Operation(summary = "启用策略合同模板")
    public ApiResponse<?> enableTemplate(@RequestParam String templateId) {
        return ApiResponse.success(catalogGovernanceService.enableTemplate(templateId));
    }

    @PostMapping("/template/disable")
    @Operation(summary = "停用策略合同模板")
    public ApiResponse<?> disableTemplate(@RequestParam String templateId) {
        return ApiResponse.success(catalogGovernanceService.disableTemplate(templateId));
    }
}
