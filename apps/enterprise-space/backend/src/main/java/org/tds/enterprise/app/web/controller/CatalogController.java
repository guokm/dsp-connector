package org.tds.enterprise.app.web.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.tds.enterprise.domain.catalog.application.CatalogApplicationService;
import org.tds.enterprise.domain.catalog.contract.dto.CatalogQueryDTO;
import org.tds.enterprise.foundation.api.ApiResponse;

/**
 * 数据目录接口。
 */
@RestController
@RequestMapping("/api/enterprise-space/catalog")
@Tag(name = "数据目录", description = "目录检索与分页接口")
public class CatalogController {
    private final CatalogApplicationService catalogApplicationService;

    public CatalogController(CatalogApplicationService catalogApplicationService) {
        this.catalogApplicationService = catalogApplicationService;
    }

    @PostMapping("/list")
    @Operation(summary = "分页查询目录资产")
    public ApiResponse<?> list(@RequestBody CatalogQueryDTO queryDTO) {
        return ApiResponse.success(catalogApplicationService.list(queryDTO));
    }

    @GetMapping("/detail")
    @Operation(summary = "查询目录资产详情")
    public ApiResponse<?> detail(@RequestParam String assetId) {
        return ApiResponse.success(catalogApplicationService.getDetail(assetId));
    }
}
