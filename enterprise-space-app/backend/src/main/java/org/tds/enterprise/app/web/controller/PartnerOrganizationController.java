package org.tds.enterprise.app.web.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.tds.enterprise.domain.partner.application.PartnerManagementService;
import org.tds.enterprise.domain.partner.contract.dto.PartnerCertificationDTO;
import org.tds.enterprise.domain.partner.contract.dto.PartnerOrganizationSaveDTO;
import org.tds.enterprise.foundation.api.ApiResponse;
import org.tds.enterprise.foundation.contract.dto.PageQueryDTO;

/**
 * 伙伴机构接口。
 */
@RestController
@RequestMapping("/api/enterprise-space/partner-organization")
@Tag(name = "伙伴机构管理", description = "伙伴机构接入管理接口")
public class PartnerOrganizationController {
    private final PartnerManagementService partnerManagementService;

    public PartnerOrganizationController(PartnerManagementService partnerManagementService) {
        this.partnerManagementService = partnerManagementService;
    }

    @PostMapping("/list")
    @Operation(summary = "分页查询伙伴机构")
    public ApiResponse<?> list(@RequestBody(required = false) PageQueryDTO queryDTO) {
        return ApiResponse.success(partnerManagementService.listOrganizations(queryDTO));
    }

    @PostMapping("/save")
    @Operation(summary = "新增伙伴机构")
    public ApiResponse<?> save(@Valid @RequestBody PartnerOrganizationSaveDTO command) {
        return ApiResponse.success(partnerManagementService.saveOrganization(command));
    }

    @PutMapping("/update")
    @Operation(summary = "更新伙伴机构")
    public ApiResponse<?> update(@Valid @RequestBody PartnerOrganizationSaveDTO command) {
        return ApiResponse.success(partnerManagementService.updateOrganization(command));
    }

    @PostMapping("/completeCertification")
    @Operation(summary = "完成伙伴认证")
    public ApiResponse<?> completeCertification(@Valid @RequestBody PartnerCertificationDTO command) {
        return ApiResponse.success(partnerManagementService.completeCertification(command));
    }
}
