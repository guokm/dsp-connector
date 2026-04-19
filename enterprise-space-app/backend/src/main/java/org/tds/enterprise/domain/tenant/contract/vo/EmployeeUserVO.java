package org.tds.enterprise.domain.tenant.contract.vo;

import java.util.List;

/**
 * 员工用户视图对象。
 */
public record EmployeeUserVO(
        String userId,
        String tenantId,
        String tenantName,
        String orgId,
        String orgName,
        String username,
        String displayName,
        String title,
        List<String> roleCodes,
        String status) {
}
