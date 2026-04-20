package org.tds.enterprise.app.web.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.tds.enterprise.domain.partner.application.PartnerManagementService;
import org.tds.enterprise.domain.partner.contract.dto.PartnerInvitationAcceptDTO;
import org.tds.enterprise.domain.partner.contract.dto.PartnerInvitationCreateDTO;
import org.tds.enterprise.foundation.api.ApiResponse;
import org.tds.enterprise.foundation.contract.dto.PageQueryDTO;
import org.tds.enterprise.foundation.tenant.TenantContextHolder;

/**
 * 伙伴邀请接口。
 */
@RestController
@RequestMapping("/api/enterprise-space/partner-invitation")
@Tag(name = "伙伴邀请", description = "伙伴邀请与接受接口")
public class PartnerInvitationController {
    private final PartnerManagementService partnerManagementService;

    public PartnerInvitationController(PartnerManagementService partnerManagementService) {
        this.partnerManagementService = partnerManagementService;
    }

    @PostMapping("/list")
    @Operation(summary = "分页查询伙伴邀请")
    public ApiResponse<?> list(@RequestBody(required = false) PageQueryDTO queryDTO) {
        return ApiResponse.success(partnerManagementService.listInvitations(queryDTO));
    }

    @PostMapping("/invite")
    @Operation(summary = "发起伙伴邀请")
    public ApiResponse<?> invite(@Valid @RequestBody PartnerInvitationCreateDTO command) {
        return ApiResponse.success(partnerManagementService.invite(command, TenantContextHolder.getOrDefault().displayName()));
    }

    @PostMapping("/acceptInvite")
    @Operation(summary = "接受伙伴邀请")
    public ApiResponse<?> acceptInvite(@Valid @RequestBody PartnerInvitationAcceptDTO command) {
        return ApiResponse.success(partnerManagementService.acceptInvite(command));
    }
}
