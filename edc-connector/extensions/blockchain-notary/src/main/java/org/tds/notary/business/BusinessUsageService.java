package org.tds.notary.business;

import org.eclipse.edc.spi.monitor.Monitor;
import org.eclipse.edc.spi.result.ServiceResult;
import org.tds.notary.TransferAuditService;
import org.tds.notary.audit.AuditLog;
import org.tds.notary.audit.MyBatisAuditService;

import java.time.Instant;
import java.util.List;

public class BusinessUsageService {
    private static final int MAX_LEDGER_TX_HASH_LENGTH = 1024;

    public static final String PROP_REQUESTER_USER_ID = "tds.business.requesterUserId";
    public static final String PROP_REQUESTER_ORG_ID = "tds.business.requesterOrgId";
    public static final String PROP_APPROVAL_TICKET = "tds.business.approvalTicket";
    public static final String PROP_USAGE_PURPOSE = "tds.business.usagePurpose";

    public static final String TRANSFER_STATUS_REQUESTED = "REQUESTED";
    public static final String REWARD_STATUS_NOT_TRIGGERED = "NOT_TRIGGERED";
    public static final String SETTLEMENT_STATUS_NOT_TRIGGERED = "NOT_TRIGGERED";

    private final Monitor monitor;
    private final MyBatisAuditService auditService;
    private final boolean enabled;

    public BusinessUsageService(Monitor monitor, MyBatisAuditService auditService, boolean enabled) {
        this.monitor = monitor;
        this.auditService = auditService;
        this.enabled = enabled;
    }

    public boolean isEnabled() {
        return enabled && auditService != null;
    }

    public ServiceResult<PlatformUsageRecord> recordTransferContext(PlatformUsageRecord request) {
        if (request == null || isBlank(request.getTransferId())) {
            return ServiceResult.badRequest("transferId is required");
        }
        if (!isEnabled()) {
            return ServiceResult.unexpected("Business usage ledger is disabled");
        }

        var existing = findExisting(request.getTransferId(), request.getContractId());
        var now = Instant.now().toString();
        PlatformUsageRecord target = existing != null ? existing : new PlatformUsageRecord();

        if (existing == null) {
            target.setTransferId(request.getTransferId());
            target.setCreateTime(now);
            target.setTransferStatus(TRANSFER_STATUS_REQUESTED);
            target.setRewardStatus(REWARD_STATUS_NOT_TRIGGERED);
            target.setRewardAmount(0L);
            target.setRewardTxHash("");
            target.setSettlementRatioBps(0);
            target.setSettlementStatus(SETTLEMENT_STATUS_NOT_TRIGGERED);
            target.setSettlementAmount(0L);
            target.setSettlementTxHash("");
        }

        merge(target, request);
        target.setUpdateTime(now);
        persist(target);
        return ServiceResult.success(target);
    }

    public ServiceResult<PlatformUsageRecord> synchronizeFromAudit(AuditLog auditLog) {
        if (auditLog == null || isBlank(auditLog.getTransferId())) {
            return ServiceResult.badRequest("Audit log with transferId is required");
        }
        if (!isEnabled()) {
            return ServiceResult.unexpected("Business usage ledger is disabled");
        }

        var existing = findExisting(auditLog.getTransferId(), auditLog.getContractId());
        var now = Instant.now().toString();
        PlatformUsageRecord target = existing != null ? existing : new PlatformUsageRecord();

        if (existing == null) {
            target.setTransferId(auditLog.getTransferId());
            target.setCreateTime(now);
            target.setRewardStatus(REWARD_STATUS_NOT_TRIGGERED);
            target.setRewardAmount(0L);
            target.setRewardTxHash("");
            target.setSettlementRatioBps(0);
            target.setSettlementStatus(SETTLEMENT_STATUS_NOT_TRIGGERED);
            target.setSettlementAmount(0L);
            target.setSettlementTxHash("");
        }

        target.setTransferId(firstNonBlank(auditLog.getTransferId(), target.getTransferId()));
        target.setContractId(firstNonBlank(auditLog.getContractId(), target.getContractId()));
        target.setAssetId(firstNonBlank(auditLog.getAssetId(), target.getAssetId()));
        target.setConnectorId(firstNonBlank(auditLog.getConnectorId(), target.getConnectorId()));
        target.setConnectorName(firstNonBlank(auditLog.getConnectorName(), target.getConnectorName()));
        target.setPublisherUserId(firstNonBlank(auditLog.getPublisherUserId(), target.getPublisherUserId()));
        target.setPublisherOrgId(firstNonBlank(auditLog.getPublisherOrgId(), target.getPublisherOrgId()));
        target.setOwnerDeptId(firstNonBlank(auditLog.getOwnerDeptId(), target.getOwnerDeptId()));
        target.setRequesterUserId(firstNonBlank(auditLog.getRequesterUserId(), target.getRequesterUserId()));
        target.setRequesterOrgId(firstNonBlank(auditLog.getRequesterOrgId(), target.getRequesterOrgId()));
        target.setApprovalTicket(firstNonBlank(auditLog.getApprovalTicket(), target.getApprovalTicket()));
        target.setUsagePurpose(firstNonBlank(auditLog.getUsagePurpose(), target.getUsagePurpose()));
        target.setProviderNodeDid(firstNonBlank(auditLog.getNodeDid(), target.getProviderNodeDid()));
        target.setRewardNodeAddress(firstNonBlank(auditLog.getRewardNodeAddress(), target.getRewardNodeAddress()));
        target.setRewardNodeDid(firstNonBlank(auditLog.getRewardNodeDid(), target.getRewardNodeDid()));
        target.setDataHash(firstNonBlank(auditLog.getDataHash(), target.getDataHash()));
        target.setDataSizeBytes(firstPositive(auditLog.getDataSizeBytes(), target.getDataSizeBytes()));
        target.setTransferStatus(firstNonBlank(auditLog.getStatus(), target.getTransferStatus(), TransferAuditService.STATUS_LOCAL_RECORDED));
        target.setUpdateTime(now);
        persist(target);
        return ServiceResult.success(target);
    }

    public ServiceResult<PlatformUsageRecord> updateRewardOutcome(String transferId, String contractId, String assetId,
            String rewardNodeAddress, String rewardNodeDid, long rewardAmount, String rewardTxHash, String rewardStatus) {
        if (isBlank(transferId) && isBlank(contractId)) {
            return ServiceResult.badRequest("transferId or contractId is required");
        }
        if (!isEnabled()) {
            return ServiceResult.unexpected("Business usage ledger is disabled");
        }

        var existing = findExisting(transferId, contractId);
        var now = Instant.now().toString();
        PlatformUsageRecord target = existing != null ? existing : new PlatformUsageRecord();

        if (existing == null) {
            target.setTransferId(firstNonBlank(transferId, contractId));
            target.setCreateTime(now);
            target.setTransferStatus(TRANSFER_STATUS_REQUESTED);
            target.setSettlementRatioBps(0);
            target.setSettlementStatus(SETTLEMENT_STATUS_NOT_TRIGGERED);
            target.setSettlementAmount(0L);
            target.setSettlementTxHash("");
        }

        target.setTransferId(firstNonBlank(transferId, target.getTransferId()));
        target.setContractId(firstNonBlank(contractId, target.getContractId()));
        target.setAssetId(firstNonBlank(assetId, target.getAssetId()));
        target.setRewardNodeAddress(firstNonBlank(rewardNodeAddress, target.getRewardNodeAddress()));
        target.setRewardNodeDid(firstNonBlank(rewardNodeDid, target.getRewardNodeDid()));
        target.setRewardAmount(Math.max(rewardAmount, target.getRewardAmount() == null ? 0L : target.getRewardAmount()));
        target.setRewardTxHash(fitLedgerTxHash(firstNonBlank(rewardTxHash, target.getRewardTxHash())));
        target.setRewardStatus(firstNonBlank(rewardStatus, target.getRewardStatus(), REWARD_STATUS_NOT_TRIGGERED));
        target.setUpdateTime(now);
        persist(target);
        return ServiceResult.success(target);
    }

    public ServiceResult<PlatformUsageRecord> updateWalletSettlementOutcome(String transferId, String contractId, String assetId,
            String connectorId, String connectorName, String walletUserId, String walletName, String walletAddress,
            String walletDid, Integer settlementRatioBps, long settlementAmount, String settlementTxHash, String settlementStatus) {
        if (isBlank(transferId) && isBlank(contractId)) {
            return ServiceResult.badRequest("transferId or contractId is required");
        }
        if (!isEnabled()) {
            return ServiceResult.unexpected("Business usage ledger is disabled");
        }

        var existing = findExisting(transferId, contractId);
        var now = Instant.now().toString();
        PlatformUsageRecord target = existing != null ? existing : new PlatformUsageRecord();

        if (existing == null) {
            target.setTransferId(firstNonBlank(transferId, contractId));
            target.setCreateTime(now);
            target.setTransferStatus(TRANSFER_STATUS_REQUESTED);
            target.setRewardStatus(REWARD_STATUS_NOT_TRIGGERED);
            target.setRewardAmount(0L);
            target.setRewardTxHash("");
        }

        target.setTransferId(firstNonBlank(transferId, target.getTransferId()));
        target.setContractId(firstNonBlank(contractId, target.getContractId()));
        target.setAssetId(firstNonBlank(assetId, target.getAssetId()));
        target.setConnectorId(firstNonBlank(connectorId, target.getConnectorId()));
        target.setConnectorName(firstNonBlank(connectorName, target.getConnectorName()));
        target.setWalletUserId(firstNonBlank(walletUserId, target.getWalletUserId()));
        target.setWalletName(firstNonBlank(walletName, target.getWalletName()));
        target.setWalletAddress(firstNonBlank(walletAddress, target.getWalletAddress()));
        target.setWalletDid(firstNonBlank(walletDid, target.getWalletDid()));
        target.setSettlementRatioBps(firstPositive(settlementRatioBps, target.getSettlementRatioBps(), 0));
        target.setSettlementAmount(Math.max(settlementAmount, target.getSettlementAmount() == null ? 0L : target.getSettlementAmount()));
        target.setSettlementTxHash(fitLedgerTxHash(firstNonBlank(settlementTxHash, target.getSettlementTxHash())));
        target.setSettlementStatus(firstNonBlank(settlementStatus, target.getSettlementStatus(), SETTLEMENT_STATUS_NOT_TRIGGERED));
        target.setUpdateTime(now);
        persist(target);
        return ServiceResult.success(target);
    }

    public PlatformUsageRecord findByTransferId(String transferId) {
        return isEnabled() ? auditService.findUsageByTransferId(transferId) : null;
    }

    public PlatformUsageRecord findLatestByContractId(String contractId) {
        return isEnabled() ? auditService.findLatestUsageByContractId(contractId) : null;
    }

    public PlatformUsageRecord findLatestByAssetId(String assetId) {
        return isEnabled() ? auditService.findLatestUsageByAssetId(assetId) : null;
    }

    public List<PlatformUsageRecord> findRecent(String publisherUserId, String requesterUserId, int limit) {
        return isEnabled() ? auditService.findRecentUsages(publisherUserId, requesterUserId, Math.max(1, limit)) : List.of();
    }

    private PlatformUsageRecord findExisting(String transferId, String contractId) {
        var byTransfer = !isBlank(transferId) ? findByTransferId(transferId) : null;
        if (byTransfer != null) {
            return byTransfer;
        }
        return !isBlank(contractId) ? findLatestByContractId(contractId) : null;
    }

    private void persist(PlatformUsageRecord record) {
        if (record.getId() == null) {
            auditService.insertUsage(record);
            monitor.debug("[Business] Inserted usage ledger row for transferId=" + record.getTransferId());
        } else {
            auditService.updateUsage(record);
            monitor.debug("[Business] Updated usage ledger row for transferId=" + record.getTransferId());
        }
    }

    private void merge(PlatformUsageRecord target, PlatformUsageRecord source) {
        target.setTransferId(firstNonBlank(source.getTransferId(), target.getTransferId()));
        target.setContractId(firstNonBlank(source.getContractId(), target.getContractId()));
        target.setAssetId(firstNonBlank(source.getAssetId(), target.getAssetId()));
        target.setConnectorId(firstNonBlank(source.getConnectorId(), target.getConnectorId()));
        target.setConnectorName(firstNonBlank(source.getConnectorName(), target.getConnectorName()));
        target.setPublisherUserId(firstNonBlank(source.getPublisherUserId(), target.getPublisherUserId()));
        target.setPublisherOrgId(firstNonBlank(source.getPublisherOrgId(), target.getPublisherOrgId()));
        target.setOwnerDeptId(firstNonBlank(source.getOwnerDeptId(), target.getOwnerDeptId()));
        target.setRequesterUserId(firstNonBlank(source.getRequesterUserId(), target.getRequesterUserId()));
        target.setRequesterOrgId(firstNonBlank(source.getRequesterOrgId(), target.getRequesterOrgId()));
        target.setApprovalTicket(firstNonBlank(source.getApprovalTicket(), target.getApprovalTicket()));
        target.setUsagePurpose(firstNonBlank(source.getUsagePurpose(), target.getUsagePurpose()));
        target.setProviderNodeDid(firstNonBlank(source.getProviderNodeDid(), target.getProviderNodeDid()));
        target.setRewardNodeAddress(firstNonBlank(source.getRewardNodeAddress(), target.getRewardNodeAddress()));
        target.setRewardNodeDid(firstNonBlank(source.getRewardNodeDid(), target.getRewardNodeDid()));
        target.setDataHash(firstNonBlank(source.getDataHash(), target.getDataHash()));
        target.setDataSizeBytes(firstPositive(source.getDataSizeBytes(), target.getDataSizeBytes()));
        target.setTransferStatus(firstNonBlank(source.getTransferStatus(), target.getTransferStatus(), TRANSFER_STATUS_REQUESTED));
        target.setRewardStatus(firstNonBlank(source.getRewardStatus(), target.getRewardStatus(), REWARD_STATUS_NOT_TRIGGERED));
        target.setRewardAmount(firstPositive(source.getRewardAmount(), target.getRewardAmount(), 0L));
        target.setRewardTxHash(fitLedgerTxHash(firstNonBlank(source.getRewardTxHash(), target.getRewardTxHash())));
        target.setWalletUserId(firstNonBlank(source.getWalletUserId(), target.getWalletUserId()));
        target.setWalletName(firstNonBlank(source.getWalletName(), target.getWalletName()));
        target.setWalletAddress(firstNonBlank(source.getWalletAddress(), target.getWalletAddress()));
        target.setWalletDid(firstNonBlank(source.getWalletDid(), target.getWalletDid()));
        target.setSettlementRatioBps(firstPositive(source.getSettlementRatioBps(), target.getSettlementRatioBps(), 0));
        target.setSettlementStatus(firstNonBlank(source.getSettlementStatus(), target.getSettlementStatus(), SETTLEMENT_STATUS_NOT_TRIGGERED));
        target.setSettlementAmount(firstPositive(source.getSettlementAmount(), target.getSettlementAmount(), 0L));
        target.setSettlementTxHash(fitLedgerTxHash(firstNonBlank(source.getSettlementTxHash(), target.getSettlementTxHash())));
    }

    private String firstNonBlank(String... values) {
        for (var value : values) {
            if (!isBlank(value)) {
                return value;
            }
        }
        return "";
    }

    private Long firstPositive(Long... values) {
        for (var value : values) {
            if (value != null && value >= 0) {
                return value;
            }
        }
        return 0L;
    }

    private Integer firstPositive(Integer... values) {
        for (var value : values) {
            if (value != null && value >= 0) {
                return value;
            }
        }
        return 0;
    }

    private String fitLedgerTxHash(String value) {
        if (isBlank(value)) {
            return "";
        }
        if (value.length() <= MAX_LEDGER_TX_HASH_LENGTH) {
            return value;
        }
        return value.substring(0, MAX_LEDGER_TX_HASH_LENGTH - 3) + "...";
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
