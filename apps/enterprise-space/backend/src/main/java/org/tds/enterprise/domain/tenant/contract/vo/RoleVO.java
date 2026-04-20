package org.tds.enterprise.domain.tenant.contract.vo;

import java.util.List;

/**
 * 角色视图对象。
 */
public record RoleVO(
        String roleId,
        String tenantId,
        String roleCode,
        String roleName,
        String dataScope,
        List<String> permissionCodes,
        String status) {
}
