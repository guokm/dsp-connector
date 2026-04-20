package org.tds.notary;

import org.eclipse.edc.connector.controlplane.transfer.spi.types.TransferProcess;
import org.eclipse.edc.spi.monitor.Monitor;
import org.eclipse.edc.spi.result.ServiceResult;
import org.tds.contract.DataContractOnChainService;
import org.tds.notary.business.BusinessUsageService;
import org.tds.notary.audit.AuditLog;
import org.tds.notary.audit.MyBatisAuditService;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 数据传输审计服务 —— 双轨存证
 * <p>
 * 轨道一（本地）：通过 {@link MyBatisAuditService} 将审计日志持久化到 MySQL。<br>
 * 轨道二（链上）：调用 DataContractNotary.sol 合约的 {@code completeTransfer()} 方法，
 * 将数据哈希值锚定到 FISCO BCOS 区块链，形成不可篡改的存证。
 * <p>
 * 调用时机：{@link org.tds.warehouse.AuditedWarehouseInputStream#close()} 触发，
 * 即数据流被消费方完整读取关闭后。
 */
public class TransferAuditService {
    public static final String STATUS_LOCAL_RECORDED = "LOCAL_RECORDED";
    public static final String STATUS_CHAIN_CONFIRMED = "CHAIN_CONFIRMED";
    public static final String STATUS_CHAIN_FAILED = "CHAIN_FAILED";
    public static final String STATUS_TRANSFER_FAILED = "TRANSFER_FAILED";

    private final Monitor monitor;
    private final MyBatisAuditService auditService;
    private final boolean auditEnabled;
    private final DataContractOnChainService onChainService;
    private final BusinessUsageService businessUsageService;
    private final Map<String, AuditLog> auditCache = new ConcurrentHashMap<>();

    public TransferAuditService(Monitor monitor, MyBatisAuditService auditService, boolean auditEnabled,
            DataContractOnChainService onChainService, BusinessUsageService businessUsageService) {
        this.monitor = monitor;
        this.auditService = auditService;
        this.auditEnabled = auditEnabled;
        this.onChainService = onChainService;
        this.businessUsageService = businessUsageService;
    }

    /**
     * 数据面读流结束后先记录本地完成事实，待控制面拿到真实 contractId 后再做链上完结。
     *
     * @param auditLog 审计日志载体
     * @return ServiceResult 包含写入后的 AuditLog 或错误信息
     */
    public ServiceResult<AuditLog> recordDataPlaneCompletion(AuditLog auditLog) {
        if (auditLog == null) {
            return ServiceResult.badRequest("Audit log payload is required.");
        }

        if (auditLog.getStatus() == null || auditLog.getStatus().isBlank()) {
            auditLog.setStatus(STATUS_LOCAL_RECORDED);
        }
        if (auditLog.getContractId() == null) {
            auditLog.setContractId("");
        }
        normalize(auditLog);

        if (auditEnabled && auditService != null) {
            try {
                auditService.insertLog(auditLog);
                monitor.debug("[Audit] Persisted data-plane completion. transferId=" + auditLog.getTransferId());
            } catch (Exception e) {
                monitor.warning("[Audit] Failed to persist audit log for transferId="
                        + auditLog.getTransferId() + ": " + e.getMessage());
                remember(auditLog);
                return ServiceResult.unexpected("Failed to persist audit log: " + e.getMessage());
            }
        }
        remember(auditLog);
        return ServiceResult.success(auditLog);
    }

    public ServiceResult<AuditLog> finalizeTransfer(TransferProcess process) {
        return finalizeTransfer(process == null ? null : process.getId(),
                process == null ? null : process.getCorrelationId(),
                process == null ? null : process.getContractId(), process);
    }

    public ServiceResult<AuditLog> finalizeTransfer(String transferId, String correlationId, String contractId) {
        return finalizeTransfer(transferId, correlationId, contractId, null);
    }

    public ServiceResult<AuditLog> finalizeTransfer(String transferId, String correlationId, String contractId, TransferProcess process) {
        var auditLog = findLatestAudit(transferId, correlationId, contractId);
        if (auditLog == null) {
            return ServiceResult.notFound("No audit log found for transfer " + transferId);
        }

        mergeBusinessContext(auditLog, process);
        if (contractId != null && !contractId.isBlank()) {
            auditLog.setContractId(contractId);
        }

        if (auditLog.getDataHash() == null || auditLog.getDataHash().isBlank()) {
            auditLog.setStatus(STATUS_CHAIN_FAILED);
            auditLog.setErrorDetail("Missing data hash, cannot finalize on chain");
            updateAudit(auditLog);
            return ServiceResult.unexpected("Missing data hash for transfer " + transferId);
        }

        if (auditLog.getContractId() == null || auditLog.getContractId().isBlank()) {
            updateAudit(auditLog);
            return ServiceResult.success(auditLog);
        }

        if (isChainReady()) {
            var chainResult = onChainService.completeTransfer(auditLog.getContractId(), auditLog.getDataHash());
            if (chainResult.succeeded()) {
                auditLog.setBlockHash(chainResult.getContent());
                auditLog.setStatus(STATUS_CHAIN_CONFIRMED);
                auditLog.setErrorDetail("");
            } else {
                auditLog.setStatus(STATUS_CHAIN_FAILED);
                auditLog.setErrorDetail(chainResult.getFailureDetail());
            }
        }

        updateAudit(auditLog);
        syncBusinessLedger(auditLog);
        return ServiceResult.success(auditLog);
    }

    public ServiceResult<AuditLog> markTransferFailed(TransferProcess process, String reason) {
        return markTransferFailed(process == null ? null : process.getId(),
                process == null ? null : process.getCorrelationId(),
                process == null ? null : process.getContractId(), reason, process);
    }

    public ServiceResult<AuditLog> markTransferFailed(String transferId, String correlationId, String contractId, String reason) {
        return markTransferFailed(transferId, correlationId, contractId, reason, null);
    }

    public ServiceResult<AuditLog> markTransferFailed(String transferId, String correlationId, String contractId, String reason, TransferProcess process) {
        var auditLog = findLatestAudit(transferId, correlationId, contractId);
        if (auditLog == null) {
            return ServiceResult.notFound("No audit log found for transfer " + transferId);
        }

        mergeBusinessContext(auditLog, process);
        if (contractId != null && !contractId.isBlank()) {
            auditLog.setContractId(contractId);
        }
        auditLog.setStatus(STATUS_TRANSFER_FAILED);
        auditLog.setErrorDetail(reason == null ? "" : reason);

        if (isChainReady() && auditLog.getContractId() != null && !auditLog.getContractId().isBlank()) {
            onChainService.markTransferFailed(auditLog.getContractId(), auditLog.getErrorDetail());
        }

        updateAudit(auditLog);
        syncBusinessLedger(auditLog);
        return ServiceResult.success(auditLog);
    }

    public AuditLog findLatestAudit(String transferId, String correlationId, String contractId) {
        AuditLog auditLog = lookupAudit(transferId);
        if (auditLog != null) {
            return auditLog;
        }
        auditLog = lookupAudit(correlationId);
        if (auditLog != null) {
            return auditLog;
        }
        return lookupByContractId(contractId);
    }

    public AuditLog findLatestAuditByAssetId(String assetId) {
        if (assetId == null || assetId.isBlank()) {
            return null;
        }
        return auditEnabled && auditService != null ? auditService.findLatestByAssetId(assetId) : null;
    }

    public boolean isChainReady() {
        return onChainService != null && onChainService.isReady();
    }

    public BusinessUsageService getBusinessUsageService() {
        return businessUsageService;
    }

    private AuditLog lookupAudit(String transferId) {
        if (transferId == null || transferId.isBlank()) {
            return null;
        }
        var cached = auditCache.get(transferId);
        if (cached != null) {
            return cached;
        }
        return auditEnabled && auditService != null ? auditService.findLatestByTransferId(transferId) : null;
    }

    private AuditLog lookupByContractId(String contractId) {
        if (contractId == null || contractId.isBlank()) {
            return null;
        }
        return auditEnabled && auditService != null ? auditService.findLatestByContractId(contractId) : null;
    }

    private void remember(AuditLog auditLog) {
        if (auditLog.getTransferId() != null && !auditLog.getTransferId().isBlank()) {
            auditCache.put(auditLog.getTransferId(), auditLog);
        }
        if (auditLog.getContractId() != null && !auditLog.getContractId().isBlank()) {
            auditCache.put(auditLog.getContractId(), auditLog);
        }
    }

    private void updateAudit(AuditLog auditLog) {
        normalize(auditLog);
        if (auditEnabled && auditService != null && auditLog.getId() != null) {
            try {
                auditService.updateLog(auditLog);
            } catch (Exception e) {
                monitor.warning("[Audit] Failed to update audit log " + auditLog.getId() + ": " + e.getMessage());
            }
        }
        remember(auditLog);
    }

    private void normalize(AuditLog auditLog) {
        if (auditLog == null) {
            return;
        }
        auditLog.setTransferId(defaultBlank(auditLog.getTransferId()));
        auditLog.setContractId(defaultBlank(auditLog.getContractId()));
        auditLog.setAssetId(defaultBlank(auditLog.getAssetId()));
        auditLog.setTransferType(defaultBlank(auditLog.getTransferType()));
        auditLog.setNodeDid(defaultBlank(auditLog.getNodeDid()));
        auditLog.setConnectorId(defaultBlank(auditLog.getConnectorId()));
        auditLog.setConnectorName(defaultBlank(auditLog.getConnectorName()));
        auditLog.setPublisherUserId(defaultBlank(auditLog.getPublisherUserId()));
        auditLog.setPublisherOrgId(defaultBlank(auditLog.getPublisherOrgId()));
        auditLog.setOwnerDeptId(defaultBlank(auditLog.getOwnerDeptId()));
        auditLog.setRequesterUserId(defaultBlank(auditLog.getRequesterUserId()));
        auditLog.setRequesterOrgId(defaultBlank(auditLog.getRequesterOrgId()));
        auditLog.setApprovalTicket(defaultBlank(auditLog.getApprovalTicket()));
        auditLog.setUsagePurpose(defaultBlank(auditLog.getUsagePurpose()));
        auditLog.setBlockHash(defaultBlank(auditLog.getBlockHash()));
        auditLog.setCreateTime(defaultBlank(auditLog.getCreateTime()));
        auditLog.setDataHash(defaultBlank(auditLog.getDataHash()));
        auditLog.setStatus(defaultBlank(auditLog.getStatus()));
        auditLog.setErrorDetail(defaultBlank(auditLog.getErrorDetail()));
        auditLog.setRewardNodeAddress(defaultBlank(auditLog.getRewardNodeAddress()));
        auditLog.setRewardNodeDid(defaultBlank(auditLog.getRewardNodeDid()));
        auditLog.setRawQuery(defaultBlank(auditLog.getRawQuery()));
        auditLog.setDataSizeBytes(auditLog.getDataSizeBytes() == null ? 0L : auditLog.getDataSizeBytes());
    }

    private String defaultBlank(String value) {
        return value == null ? "" : value;
    }

    private void mergeBusinessContext(AuditLog auditLog, TransferProcess process) {
        if (auditLog == null) {
            return;
        }

        var existingContext = businessUsageService != null
                ? businessUsageService.findByTransferId(auditLog.getTransferId())
                : null;

        if (auditLog.getAssetId() == null || auditLog.getAssetId().isBlank()) {
            auditLog.setAssetId(firstNonBlank(
                    existingContext == null ? null : existingContext.getAssetId(),
                    assetId(process)));
        }
        auditLog.setRequesterUserId(firstNonBlank(
                auditLog.getRequesterUserId(),
                property(process, BusinessUsageService.PROP_REQUESTER_USER_ID),
                existingContext == null ? null : existingContext.getRequesterUserId()));
        auditLog.setRequesterOrgId(firstNonBlank(
                auditLog.getRequesterOrgId(),
                property(process, BusinessUsageService.PROP_REQUESTER_ORG_ID),
                existingContext == null ? null : existingContext.getRequesterOrgId()));
        auditLog.setApprovalTicket(firstNonBlank(
                auditLog.getApprovalTicket(),
                property(process, BusinessUsageService.PROP_APPROVAL_TICKET),
                existingContext == null ? null : existingContext.getApprovalTicket()));
        auditLog.setUsagePurpose(firstNonBlank(
                auditLog.getUsagePurpose(),
                property(process, BusinessUsageService.PROP_USAGE_PURPOSE),
                existingContext == null ? null : existingContext.getUsagePurpose()));
        auditLog.setPublisherUserId(firstNonBlank(
                auditLog.getPublisherUserId(),
                existingContext == null ? null : existingContext.getPublisherUserId()));
        auditLog.setConnectorId(firstNonBlank(
                auditLog.getConnectorId(),
                existingContext == null ? null : existingContext.getConnectorId()));
        auditLog.setConnectorName(firstNonBlank(
                auditLog.getConnectorName(),
                existingContext == null ? null : existingContext.getConnectorName()));
        auditLog.setPublisherOrgId(firstNonBlank(
                auditLog.getPublisherOrgId(),
                existingContext == null ? null : existingContext.getPublisherOrgId()));
        auditLog.setOwnerDeptId(firstNonBlank(
                auditLog.getOwnerDeptId(),
                existingContext == null ? null : existingContext.getOwnerDeptId()));
    }

    private void syncBusinessLedger(AuditLog auditLog) {
        if (businessUsageService == null || auditLog == null) {
            return;
        }

        var result = businessUsageService.synchronizeFromAudit(auditLog);
        if (result.failed()) {
            monitor.warning("[Business] Failed to sync usage ledger for transfer "
                    + auditLog.getTransferId() + ": " + result.getFailureDetail());
        }
    }

    private String property(TransferProcess process, String key) {
        if (process == null || process.getPrivateProperties() == null) {
            return null;
        }
        var value = process.getPrivateProperties().get(key);
        return value == null ? null : String.valueOf(value);
    }

    private String assetId(TransferProcess process) {
        if (process == null) {
            return null;
        }
        try {
            return process.getAssetId();
        } catch (Exception ignored) {
            return null;
        }
    }

    private String firstNonBlank(String... values) {
        for (var value : values) {
            if (value != null && !value.isBlank()) {
                return value;
            }
        }
        return "";
    }
}
