package org.tds.enterprise.domain.identity.contract.vo;

/**
 * 当前用户权限点。
 */
public record PermissionPointVO(
        String permissionCode,
        String permissionName,
        String permissionType) {
}
