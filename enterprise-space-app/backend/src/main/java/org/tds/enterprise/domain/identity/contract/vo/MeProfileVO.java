package org.tds.enterprise.domain.identity.contract.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

/**
 * 当前用户信息。
 */
@Schema(description = "当前登录用户信息")
public record MeProfileVO(
        String userId,
        String username,
        String displayName,
        String tenantId,
        String tenantName,
        String orgId,
        String orgName,
        String userType,
        String title,
        List<String> roleCodes) {
}
