package org.tds.enterprise.domain.catalog.contract.dto;

/**
 * 目录策略同步命令。
 */
public record CatalogPolicySyncDTO(
        String policyName,
        String policyValue,
        String policyDescription,
        String policyRaw) {
}
