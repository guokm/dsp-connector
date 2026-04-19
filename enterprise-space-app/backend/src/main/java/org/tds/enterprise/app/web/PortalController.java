package org.tds.enterprise.app.web;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.tds.enterprise.domain.contract.AccessRequestCreateRequest;
import org.tds.enterprise.domain.contract.ApprovalDecisionRequest;
import org.tds.enterprise.domain.contract.IdentityProviderSaveRequest;
import org.tds.enterprise.domain.contract.LoginRequest;
import org.tds.enterprise.domain.contract.PartnerInvitationRequest;
import org.tds.enterprise.domain.contract.PublishAssetRequest;
import org.tds.enterprise.domain.identity.IdentityApplicationService;
import org.tds.enterprise.domain.portal.PortalApplicationService;
import org.tds.enterprise.foundation.api.ApiResponse;
import org.tds.enterprise.foundation.api.ApiResponses;

import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class PortalController {

    private final IdentityApplicationService identityApplicationService;
    private final PortalApplicationService portalApplicationService;

    public PortalController(
            IdentityApplicationService identityApplicationService,
            PortalApplicationService portalApplicationService
    ) {
        this.identityApplicationService = identityApplicationService;
        this.portalApplicationService = portalApplicationService;
    }

    @GetMapping("/overview")
    public ApiResponse<?> overview(HttpServletRequest request) {
        return ApiResponses.success(portalApplicationService.getOverview(), request);
    }

    @PostMapping("/auth/login")
    public ApiResponse<?> login(@Valid @RequestBody LoginRequest body, HttpServletRequest request) {
        return ApiResponses.success(identityApplicationService.login(body), request);
    }

    @GetMapping("/identity/providers")
    public ApiResponse<?> identityProviders(HttpServletRequest request) {
        return ApiResponses.success(identityApplicationService.listProviders(), request);
    }

    @PostMapping("/identity/providers/save")
    public ApiResponse<?> saveIdentityProvider(@Valid @RequestBody IdentityProviderSaveRequest body, HttpServletRequest request) {
        return ApiResponses.success(identityApplicationService.saveProvider(body), request);
    }

    @GetMapping("/identity/status")
    public ApiResponse<?> identityStatus(HttpServletRequest request) {
        return ApiResponses.success(identityApplicationService.getIdentityStatus(), request);
    }

    @GetMapping("/tenants")
    public ApiResponse<?> tenants(HttpServletRequest request) {
        return ApiResponses.success(portalApplicationService.getTenants(), request);
    }

    @GetMapping("/partners")
    public ApiResponse<?> partners(HttpServletRequest request) {
        return ApiResponses.success(portalApplicationService.getPartners(), request);
    }

    @GetMapping("/partners/invitations")
    public ApiResponse<?> partnerInvitations(HttpServletRequest request) {
        return ApiResponses.success(portalApplicationService.getInvitations(), request);
    }

    @PostMapping("/partners/invitations")
    public ApiResponse<?> invitePartner(@Valid @RequestBody PartnerInvitationRequest body, HttpServletRequest request) {
        return ApiResponses.success(portalApplicationService.invitePartner(body), request);
    }

    @PostMapping("/partners/invitations/{invitationCode}/accept")
    public ApiResponse<?> acceptPartnerInvitation(
            @PathVariable String invitationCode,
            @Valid @RequestBody ApprovalDecisionRequest body,
            HttpServletRequest request
    ) {
        return ApiResponses.success(portalApplicationService.acceptInvitation(invitationCode, body), request);
    }

    @GetMapping("/assets")
    public ApiResponse<?> assets(HttpServletRequest request) {
        return ApiResponses.success(portalApplicationService.getAssets(), request);
    }

    @PostMapping("/assets/publish")
    public ApiResponse<?> publish(@Valid @RequestBody PublishAssetRequest body, HttpServletRequest request) {
        return ApiResponses.success(portalApplicationService.publishAsset(body), request);
    }

    @GetMapping("/assets/reviews")
    public ApiResponse<?> assetReviews(HttpServletRequest request) {
        return ApiResponses.success(portalApplicationService.getAssetReviews(), request);
    }

    @PostMapping("/assets/{assetCode}/approve")
    public ApiResponse<?> approveAsset(
            @PathVariable String assetCode,
            @Valid @RequestBody ApprovalDecisionRequest body,
            HttpServletRequest request
    ) {
        return ApiResponses.success(portalApplicationService.approveAsset(assetCode, body), request);
    }

    @PostMapping("/assets/{assetCode}/reject")
    public ApiResponse<?> rejectAsset(
            @PathVariable String assetCode,
            @Valid @RequestBody ApprovalDecisionRequest body,
            HttpServletRequest request
    ) {
        return ApiResponses.success(portalApplicationService.rejectAsset(assetCode, body), request);
    }

    @GetMapping("/access-requests")
    public ApiResponse<?> accessRequests(HttpServletRequest request) {
        return ApiResponses.success(portalApplicationService.getAccessRequests(), request);
    }

    @PostMapping("/access-requests")
    public ApiResponse<?> createAccessRequest(@Valid @RequestBody AccessRequestCreateRequest body, HttpServletRequest request) {
        return ApiResponses.success(portalApplicationService.createAccessRequest(body), request);
    }

    @GetMapping("/audit-events")
    public ApiResponse<?> auditEvents(HttpServletRequest request) {
        return ApiResponses.success(portalApplicationService.getAuditEvents(), request);
    }

    @GetMapping("/tds/integrations")
    public ApiResponse<?> integrationLogs(HttpServletRequest request) {
        return ApiResponses.success(portalApplicationService.getIntegrationLogs(), request);
    }

    @GetMapping("/functional-checks")
    public ApiResponse<?> functionalChecks(HttpServletRequest request) {
        Map<String, Object> response = new LinkedHashMap<>();
        response.put("checkedAt", portalApplicationService.getTodayTag());
        response.put("checks", portalApplicationService.getFunctionalChecks());
        response.put("gaps", portalApplicationService.getCapabilityGaps());
        return ApiResponses.success(response, request);
    }
}
