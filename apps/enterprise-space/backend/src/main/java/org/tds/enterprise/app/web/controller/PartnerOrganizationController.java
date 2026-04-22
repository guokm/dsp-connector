package org.tds.enterprise.app.web.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.tds.enterprise.domain.partner.application.PartnerManagementService;
import org.tds.enterprise.domain.partner.contract.dto.PartnerCertificationDTO;
import org.tds.enterprise.domain.partner.contract.dto.PartnerOrganizationSaveDTO;
import org.tds.enterprise.domain.trust.application.TrustProfileQueryService;
import org.tds.enterprise.domain.trust.contract.dto.PartnerCredentialIssueRequestDTO;
import org.tds.enterprise.foundation.api.ApiResponse;
import org.tds.enterprise.foundation.contract.dto.PageQueryDTO;
import org.tds.enterprise.foundation.integration.wallet.application.MyWalletQueryService;
import org.tds.enterprise.foundation.integration.wallet.contract.dto.SettlementRatioUpdateDTO;

/**
 * 伙伴机构接口。
 */
@RestController
@RequestMapping("/api/enterprise-space/partner-organization")
@Tag(name = "伙伴机构管理", description = "伙伴机构接入管理接口")
public class PartnerOrganizationController {
    private final PartnerManagementService partnerManagementService;
    private final TrustProfileQueryService trustProfileQueryService;
    private final MyWalletQueryService myWalletQueryService;

    public PartnerOrganizationController(
            PartnerManagementService partnerManagementService,
            TrustProfileQueryService trustProfileQueryService,
            MyWalletQueryService myWalletQueryService) {
        this.partnerManagementService = partnerManagementService;
        this.trustProfileQueryService = trustProfileQueryService;
        this.myWalletQueryService = myWalletQueryService;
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

    @GetMapping("/{partnerOrgId}/trust-profile")
    @Operation(summary = "查询伙伴机构可信身份")
    public ApiResponse<?> trustProfile(@PathVariable String partnerOrgId) {
        return ApiResponse.success(trustProfileQueryService.partnerTrustProfile(partnerOrgId));
    }

    @PostMapping("/{partnerOrgId}/trust-profile/sync")
    @Operation(summary = "同步伙伴机构可信身份")
    public ApiResponse<?> syncTrustProfile(@PathVariable String partnerOrgId) {
        return ApiResponse.success(trustProfileQueryService.syncPartnerTrustProfile(partnerOrgId));
    }

    @PostMapping("/{partnerOrgId}/credential/issue")
    @Operation(summary = "签发伙伴机构可信身份凭证")
    public ApiResponse<?> issueCredential(
            @PathVariable String partnerOrgId,
            @RequestBody(required = false) PartnerCredentialIssueRequestDTO command) {
        return ApiResponse.success(trustProfileQueryService.issuePartnerCredential(partnerOrgId, command));
    }

    @GetMapping("/{partnerOrgId}/wallet")
    @Operation(summary = "查询伙伴机构钱包")
    public ApiResponse<?> wallet(@PathVariable String partnerOrgId) {
        return ApiResponse.success(myWalletQueryService.partnerWallet(partnerOrgId));
    }

    @PostMapping("/{partnerOrgId}/wallet/sync")
    @Operation(summary = "同步伙伴机构钱包")
    public ApiResponse<?> syncWallet(@PathVariable String partnerOrgId) {
        return ApiResponse.success(myWalletQueryService.syncPartnerWallet(partnerOrgId));
    }

    @PostMapping("/{partnerOrgId}/wallet/export")
    @Operation(summary = "审计伙伴机构钱包导出动作")
    public ApiResponse<?> exportWallet(@PathVariable String partnerOrgId) {
        return ApiResponse.success(myWalletQueryService.recordPartnerWalletExport(partnerOrgId));
    }

    @PostMapping("/{partnerOrgId}/wallet/settlement-ratio")
    @Operation(summary = "调整伙伴机构钱包分账比例")
    public ApiResponse<?> updateSettlementRatio(
            @PathVariable String partnerOrgId,
            @Valid @RequestBody SettlementRatioUpdateDTO command) {
        return ApiResponse.success(myWalletQueryService.updatePartnerSettlementRatio(partnerOrgId, command.settlementRatioBps()));
    }
}
