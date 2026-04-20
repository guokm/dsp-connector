package org.tds.enterprise.foundation.ops.contract.vo;

/**
 * 单项运维检查结果。
 */
public record OperationalCheckVO(
        String code,
        String name,
        String status,
        String summary,
        String detail) {
}
