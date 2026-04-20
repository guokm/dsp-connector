package org.tds.enterprise.domain.applicationform.contract.vo;

/**
 * 申请项视图对象。
 */
public record ApplicationItemVO(
        String itemId,
        String applicationOrderNo,
        String assetName,
        String purpose,
        String useDuration,
        String targetSystem,
        String approvalTicket,
        String dataScope,
        String useStartDate,
        String useEndDate) {
}
