package org.tds.enterprise.domain.trust.contract.vo;

/**
 * 可信身份与钱包用户侧操作结果。
 */
public record IdentityWalletOperationVO(
        String operationId,
        String operationType,
        String subjectId,
        String status,
        String message,
        String operatedAt) {
}
