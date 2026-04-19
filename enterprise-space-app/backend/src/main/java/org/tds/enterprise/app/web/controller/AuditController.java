package org.tds.enterprise.app.web.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.tds.enterprise.domain.audit.application.AuditTrailService;
import org.tds.enterprise.foundation.api.ApiResponse;
import org.tds.enterprise.foundation.contract.dto.PageQueryDTO;
import org.tds.enterprise.foundation.integration.log.persistence.repository.IntegrationAuditLogRepository;
import org.tds.enterprise.foundation.tenant.TenantContextHolder;

/**
 * 审计中心接口。
 */
@RestController
@RequestMapping("/api/enterprise-space/audit")
@Tag(name = "审计中心", description = "登录、操作、集成与通知审计接口")
public class AuditController {
    private final AuditTrailService auditTrailService;
    private final IntegrationAuditLogRepository integrationAuditLogRepository;

    public AuditController(
            AuditTrailService auditTrailService,
            IntegrationAuditLogRepository integrationAuditLogRepository) {
        this.auditTrailService = auditTrailService;
        this.integrationAuditLogRepository = integrationAuditLogRepository;
    }

    @PostMapping("/login/list")
    @Operation(summary = "分页查询登录审计")
    public ApiResponse<?> loginList(@RequestBody(required = false) PageQueryDTO queryDTO) {
        return ApiResponse.success(auditTrailService.listLoginAudits(queryDTO));
    }

    @PostMapping("/operation/list")
    @Operation(summary = "分页查询操作审计")
    public ApiResponse<?> operationList(@RequestBody(required = false) PageQueryDTO queryDTO) {
        return ApiResponse.success(auditTrailService.listOperationAudits(queryDTO));
    }

    @PostMapping("/integration/list")
    @Operation(summary = "分页查询集成审计")
    public ApiResponse<?> integrationList(@RequestBody(required = false) PageQueryDTO queryDTO) {
        return ApiResponse.success(integrationAuditLogRepository.pageLogs(queryDTO));
    }

    @PostMapping("/notification/list")
    @Operation(summary = "分页查询通知记录")
    public ApiResponse<?> notificationList(@RequestBody(required = false) PageQueryDTO queryDTO) {
        return ApiResponse.success(auditTrailService.listNotifications(queryDTO, TenantContextHolder.getOrDefault().displayName()));
    }

    @PostMapping("/notification/markRead")
    @Operation(summary = "标记通知已读")
    public ApiResponse<Void> markRead(@RequestParam String notificationId) {
        auditTrailService.markNotificationRead(notificationId, TenantContextHolder.getOrDefault().displayName());
        return ApiResponse.success(null);
    }
}
