package org.tds.enterprise.domain.identity.contract.vo;

/**
 * 当前用户菜单项。
 */
public record MenuItemVO(
        String permissionCode,
        String permissionName,
        String routePath,
        String parentCode,
        Integer sortOrder) {
}
