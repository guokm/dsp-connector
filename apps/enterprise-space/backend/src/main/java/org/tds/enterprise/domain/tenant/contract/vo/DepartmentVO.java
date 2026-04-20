package org.tds.enterprise.domain.tenant.contract.vo;

/**
 * 部门视图对象。
 */
public record DepartmentVO(
        String departmentId,
        String tenantId,
        String orgId,
        String departmentName,
        String parentId,
        String leaderName,
        String status) {
}
