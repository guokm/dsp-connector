package org.tds.enterprise.domain.identity.model;

import java.util.List;

/**
 * 企业用户模型。
 */
public record EnterpriseUser(
        String userId,
        String tenantId,
        String tenantName,
        String orgId,
        String orgName,
        String username,
        String password,
        String displayName,
        String userType,
        String title,
        List<String> roleCodes) {
}
