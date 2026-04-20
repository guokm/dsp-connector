package org.tds.enterprise.app.web.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.tds.enterprise.foundation.api.ApiResponse;
import org.tds.enterprise.foundation.ops.OperationalReadinessService;
import org.tds.enterprise.foundation.ops.contract.vo.FunctionalChecksVO;

/**
 * 运维健康与功能验收接口。
 */
@RestController
@Tag(name = "运维健康", description = "企业应用健康检查、功能检查与可信数据空间联通性验收接口")
public class OpsController {
    private final OperationalReadinessService readinessService;

    public OpsController(OperationalReadinessService readinessService) {
        this.readinessService = readinessService;
    }

    @GetMapping({"/api/functional-checks", "/api/enterprise-space/ops/functional-checks", "/api/enterprise-space/ops/readiness"})
    @Operation(summary = "聚合功能检查", description = "检查 MySQL、Redis 兜底、TDS 底座、身份签发、持久化拓扑和核心业务种子数据")
    public ApiResponse<FunctionalChecksVO> functionalChecks() {
        return ApiResponse.success(readinessService.check());
    }
}
