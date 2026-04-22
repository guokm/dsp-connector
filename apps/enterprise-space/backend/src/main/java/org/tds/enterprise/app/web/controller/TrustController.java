package org.tds.enterprise.app.web.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.tds.enterprise.domain.trust.application.TrustCredentialExpiryReminder;
import org.tds.enterprise.domain.trust.application.TrustManagementService;
import org.tds.enterprise.domain.trust.contract.dto.StsTokenIssueDTO;
import org.tds.enterprise.domain.trust.contract.dto.TrustedCredentialIssueDTO;
import org.tds.enterprise.domain.trust.contract.dto.TrustedCredentialRevokeDTO;
import org.tds.enterprise.domain.trust.contract.dto.TrustedIssuerSaveDTO;
import org.tds.enterprise.foundation.api.ApiResponse;
import org.tds.enterprise.foundation.contract.dto.PageQueryDTO;

/**
 * 可信身份治理接口。
 */
@RestController
@RequestMapping("/api/enterprise-space/trust")
@Tag(name = "可信身份治理", description = "可信签发方、VC 凭证生命周期与 STS 票据接口")
public class TrustController {
    private final TrustManagementService trustManagementService;
    private final TrustCredentialExpiryReminder trustCredentialExpiryReminder;

    public TrustController(
            TrustManagementService trustManagementService,
            TrustCredentialExpiryReminder trustCredentialExpiryReminder) {
        this.trustManagementService = trustManagementService;
        this.trustCredentialExpiryReminder = trustCredentialExpiryReminder;
    }

    @GetMapping("/issuer/status")
    @Operation(summary = "刷新并查询底座身份签发服务状态")
    public ApiResponse<?> issuerStatus() {
        return ApiResponse.success(trustManagementService.refreshIssuerStatus());
    }

    @PostMapping("/issuer/list")
    @Operation(summary = "分页查询可信签发方")
    public ApiResponse<?> listIssuers(@RequestBody(required = false) PageQueryDTO queryDTO) {
        return ApiResponse.success(trustManagementService.listIssuers(queryDTO));
    }

    @PostMapping("/issuer/save")
    @Operation(summary = "新增或更新可信签发方")
    public ApiResponse<?> saveIssuer(@Valid @RequestBody TrustedIssuerSaveDTO command) {
        return ApiResponse.success(trustManagementService.saveIssuer(command));
    }

    @PostMapping("/credential/list")
    @Operation(summary = "分页查询可信身份凭证")
    public ApiResponse<?> listCredentials(@RequestBody(required = false) PageQueryDTO queryDTO) {
        return ApiResponse.success(trustManagementService.listCredentials(queryDTO));
    }

    @PostMapping("/credential/issue")
    @Operation(summary = "为伙伴机构签发可信身份凭证")
    public ApiResponse<?> issueCredential(@Valid @RequestBody TrustedCredentialIssueDTO command) {
        return ApiResponse.success(trustManagementService.issueCredential(command));
    }

    @PostMapping("/credential/verify")
    @Operation(summary = "校验可信身份凭证")
    public ApiResponse<?> verifyCredential(@RequestParam String credentialId) {
        return ApiResponse.success(trustManagementService.verifyCredential(credentialId));
    }

    @PostMapping("/credential/revoke")
    @Operation(summary = "撤销可信身份凭证")
    public ApiResponse<?> revokeCredential(@Valid @RequestBody TrustedCredentialRevokeDTO command) {
        return ApiResponse.success(trustManagementService.revokeCredential(command));
    }

    @PostMapping("/sts/list")
    @Operation(summary = "分页查询 STS 访问授权")
    public ApiResponse<?> listStsGrants(@RequestBody(required = false) PageQueryDTO queryDTO) {
        return ApiResponse.success(trustManagementService.listStsGrants(queryDTO));
    }

    @PostMapping("/sts/issue")
    @Operation(summary = "基于可信身份凭证签发 STS 访问票据")
    public ApiResponse<?> issueStsToken(@Valid @RequestBody StsTokenIssueDTO command) {
        return ApiResponse.success(trustManagementService.issueStsToken(command));
    }

    @PostMapping("/credential/expiry-scan")
    @Operation(summary = "扫描即将过期的可信身份凭证")
    public ApiResponse<?> scanExpiringCredentials(@RequestParam(defaultValue = "30") int days) {
        return ApiResponse.success(trustCredentialExpiryReminder.scanExpiringCredentials(days));
    }
}
