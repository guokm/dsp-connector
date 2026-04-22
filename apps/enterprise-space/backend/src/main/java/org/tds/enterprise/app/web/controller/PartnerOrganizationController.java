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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.tds.enterprise.domain.audit.application.AuditTrailService;
import org.tds.enterprise.domain.partner.application.PartnerManagementService;
import org.tds.enterprise.domain.partner.contract.dto.PartnerCertificationDTO;
import org.tds.enterprise.domain.partner.contract.dto.PartnerOrganizationSaveDTO;
import org.tds.enterprise.domain.trust.application.TrustProfileQueryService;
import org.tds.enterprise.domain.trust.contract.dto.PartnerCredentialIssueRequestDTO;
import org.tds.enterprise.domain.trust.contract.dto.PartnerCredentialRevokeRequestDTO;
import org.tds.enterprise.domain.trust.contract.dto.PartnerStsIssueRequestDTO;
import org.tds.enterprise.foundation.api.ApiResponse;
import org.tds.enterprise.foundation.contract.dto.PageQueryDTO;
import org.tds.enterprise.foundation.integration.wallet.application.MyWalletQueryService;
import org.tds.enterprise.foundation.integration.wallet.contract.dto.SettlementRatioUpdateDTO;
import org.tds.enterprise.foundation.integration.wallet.contract.dto.SettlementReviewRequestDTO;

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
    private final AuditTrailService auditTrailService;

    public PartnerOrganizationController(
            PartnerManagementService partnerManagementService,
            TrustProfileQueryService trustProfileQueryService,
            MyWalletQueryService myWalletQueryService,
            AuditTrailService auditTrailService) {
        this.partnerManagementService = partnerManagementService;
        this.trustProfileQueryService = trustProfileQueryService;
        this.myWalletQueryService = myWalletQueryService;
        this.auditTrailService = auditTrailService;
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

    @PostMapping("/{partnerOrgId}/credential/verify")
    @Operation(summary = "校验伙伴机构可信身份凭证")
    public ApiResponse<?> verifyCredential(@PathVariable String partnerOrgId, @RequestParam String credentialId) {
        return ApiResponse.success(trustProfileQueryService.verifyPartnerCredential(partnerOrgId, credentialId));
    }

    @PostMapping("/{partnerOrgId}/credential/revoke")
    @Operation(summary = "撤销伙伴机构可信身份凭证")
    public ApiResponse<?> revokeCredential(
            @PathVariable String partnerOrgId,
            @RequestBody(required = false) PartnerCredentialRevokeRequestDTO command) {
        return ApiResponse.success(trustProfileQueryService.revokePartnerCredential(partnerOrgId, command));
    }

    @PostMapping("/{partnerOrgId}/sts/issue")
    @Operation(summary = "签发伙伴机构 STS 访问授权")
    public ApiResponse<?> issueStsToken(
            @PathVariable String partnerOrgId,
            @RequestBody(required = false) PartnerStsIssueRequestDTO command) {
        return ApiResponse.success(trustProfileQueryService.issuePartnerStsToken(partnerOrgId, command));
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

    @PostMapping("/{partnerOrgId}/wallet/reconcile")
    @Operation(summary = "执行伙伴机构钱包对账")
    public ApiResponse<?> reconcileWallet(@PathVariable String partnerOrgId) {
        return ApiResponse.success(myWalletQueryService.reconcilePartnerWallet(partnerOrgId));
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

    @PostMapping("/{partnerOrgId}/wallet/settlements/review-request")
    @Operation(summary = "发起伙伴机构钱包结算复核")
    public ApiResponse<?> requestSettlementReview(
            @PathVariable String partnerOrgId,
            @RequestBody(required = false) SettlementReviewRequestDTO command) {
        return ApiResponse.success(myWalletQueryService.requestPartnerSettlementReview(partnerOrgId, command));
    }

    @PostMapping("/{partnerOrgId}/audit-records")
    @Operation(summary = "查询伙伴机构身份钱包操作审计")
    public ApiResponse<?> auditRecords(
            @PathVariable String partnerOrgId,
            @RequestBody(required = false) PageQueryDTO queryDTO) {
        trustProfileQueryService.partnerTrustProfile(partnerOrgId);
        return ApiResponse.success(auditTrailService.listOperationAuditsByBusinessId(partnerOrgId, queryDTO));
    }
}
