package org.tds.enterprise.domain.catalog.contract.vo;

/**
 * 目录策略视图。
 */
public record CatalogPolicyViewVO(
        String policyName,
        String policyValue,
        String policyDescription) {
}
