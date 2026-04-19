package org.tds.enterprise.domain.identity.contract.vo;

import java.util.List;

/**
 * 刷新会话返回对象。
 */
public record RefreshTokenVO(
        String accessToken,
        String userId,
        String displayName,
        String tenantId,
        String orgId,
        String userType,
        List<String> roleCodes) {
}
