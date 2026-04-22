package org.tds.enterprise.foundation.integration.wallet.contract.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/**
 * 伙伴钱包分账比例调整请求。
 */
public record SettlementRatioUpdateDTO(
        @NotNull(message = "分账比例不能为空")
        @Min(value = 0, message = "分账比例不能小于 0")
        @Max(value = 10000, message = "分账比例不能大于 10000")
        Integer settlementRatioBps) {
}
