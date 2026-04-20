package org.tds.enterprise.foundation.ops.contract.vo;

import java.time.Instant;
import java.util.List;
import java.util.Map;

/**
 * 企业应用聚合功能检查结果。
 */
public record FunctionalChecksVO(
        String status,
        Boolean ready,
        Instant checkedAt,
        Map<String, Long> counters,
        List<OperationalCheckVO> checks,
        List<String> recommendations) {
}
