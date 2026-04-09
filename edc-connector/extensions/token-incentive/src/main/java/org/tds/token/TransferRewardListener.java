package org.tds.token;

import org.eclipse.edc.connector.controlplane.transfer.spi.observe.TransferProcessListener;
import org.eclipse.edc.connector.controlplane.transfer.spi.types.TransferProcess;
import org.eclipse.edc.spi.monitor.Monitor;
import org.tds.notary.TransferAuditService;
import org.tds.notary.audit.AuditLog;
import org.tds.notary.business.BusinessUsageService;

/**
 * EDC 数据传输完成监听器 —— Token 激励触发点
 * <p>
 * 实现 {@link TransferProcessListener}，在 EDC TransferProcess 状态机变更时被回调。
 * <p>
 * 核心钩子：
 * <ul>
 *   <li>{@link #completed} — 传输成功完成，计算流量奖励并调用 {@link TokenRewardService}</li>
 *   <li>{@link #failed}    — 传输失败，记录日志，不发放奖励</li>
 * </ul>
 * <p>
 * 传输完成时，优先从本地审计台账读取真实字节数和奖励目标。
 * 若台账不存在，则回退到 TransferProcess 私有属性和默认值。
 */
public class TransferRewardListener implements TransferProcessListener {

    /** AuditedWarehouseInputStream 写入的传输字节数 property key */
    static final String PROP_TRANSFER_BYTES = "tds.transfer.bytes";

    /** 奖励接收节点的地址 property key（Provider 侧自定义，可通过 Asset properties 传入） */
    static final String PROP_REWARD_ADDRESS = "tds.reward.nodeAddress";

    /** 奖励接收节点的 DID property key */
    static final String PROP_REWARD_DID = "tds.reward.nodeDid";

    /** 默认传输估算字节数（1 MB），当无法获取真实值时使用 */
    private static final long DEFAULT_BYTES = 1024 * 1024L;

    private final Monitor monitor;
    private final TokenRewardService tokenRewardService;
    private final TransferAuditService transferAuditService;
    private final BusinessUsageService businessUsageService;
    private final String defaultNodeAddress;
    private final String defaultNodeDid;

    public TransferRewardListener(Monitor monitor,
            TokenRewardService tokenRewardService,
            TransferAuditService transferAuditService,
            BusinessUsageService businessUsageService,
            String defaultNodeAddress,
            String defaultNodeDid) {
        this.monitor = monitor;
        this.tokenRewardService = tokenRewardService;
        this.transferAuditService = transferAuditService;
        this.businessUsageService = businessUsageService;
        this.defaultNodeAddress = defaultNodeAddress;
        this.defaultNodeDid = defaultNodeDid;
    }

    /**
     * 传输完成：触发 Token 奖励
     */
    @Override
    public void completed(TransferProcess process) {
        String contractId = firstNonBlank(process.getContractId(), process.getCorrelationId(), process.getId());
        AuditLog auditLog = transferAuditService != null
                ? transferAuditService.findLatestAudit(process.getId(), process.getCorrelationId(), process.getContractId())
                : null;

        long dataBytes = auditLog != null && auditLog.getDataSizeBytes() != null && auditLog.getDataSizeBytes() > 0
                ? auditLog.getDataSizeBytes()
                : parseBytes(stringProperty(process, PROP_TRANSFER_BYTES));

        String nodeAddress = firstNonBlank(auditValue(auditLog, AuditLog::getRewardNodeAddress), stringProperty(process, PROP_REWARD_ADDRESS), defaultNodeAddress);
        String nodeDid = firstNonBlank(auditValue(auditLog, AuditLog::getRewardNodeDid), stringProperty(process, PROP_REWARD_DID), defaultNodeDid);

        if (nodeAddress == null || nodeAddress.isBlank()) {
            monitor.warning("[Token] No reward node address for transfer " + process.getId()
                    + "; skipping reward. Set tds.token.reward.default.node.address in config.");
            return;
        }

        monitor.info("[Token] Transfer COMPLETED. processId=" + process.getId()
                + " contractId=" + contractId
                + " dataBytes=" + dataBytes
                + " rewardTarget=" + nodeAddress);

        var result = tokenRewardService.reward(contractId, nodeAddress, nodeDid, dataBytes);
        if (result.succeeded()) {
            var outcome = result.getContent();
            monitor.info("[Token] Reward issued. ledgerRecordId=" + outcome.recordId());
            syncBusinessReward(process, auditLog, nodeAddress, nodeDid, outcome);
        } else {
            monitor.warning("[Token] Reward failed: " + result.getFailureDetail());
            syncBusinessReward(process, auditLog, nodeAddress, nodeDid,
                    new TokenRewardOutcome(null, contractId + ":" + nodeAddress, contractId, 0L,
                            "CHAIN_ERROR:" + result.getFailureDetail(), "FAILED"));
        }
    }

    /**
     * 传输终止（用户取消）：不发放奖励
     */
    @Override
    public void terminated(TransferProcess process) {
        monitor.info("[Token] Transfer TERMINATED. processId=" + process.getId()
                + " reason=" + process.getErrorDetail());
    }

    // ---------- helpers ----------

    private long parseBytes(String raw) {
        if (raw == null || raw.isBlank()) return DEFAULT_BYTES;
        try {
            long v = Long.parseLong(raw.trim());
            return v > 0 ? v : DEFAULT_BYTES;
        } catch (NumberFormatException e) {
            return DEFAULT_BYTES;
        }
    }

    private String stringProperty(TransferProcess process, String key) {
        var value = process.getPrivateProperties().get(key);
        return value == null ? null : String.valueOf(value);
    }

    private String firstNonBlank(String... values) {
        for (String value : values) {
            if (value != null && !value.isBlank()) {
                return value;
            }
        }
        return null;
    }

    private String auditValue(AuditLog auditLog, java.util.function.Function<AuditLog, String> extractor) {
        if (auditLog == null) {
            return null;
        }
        return extractor.apply(auditLog);
    }

    private void syncBusinessReward(TransferProcess process, AuditLog auditLog, String nodeAddress, String nodeDid, TokenRewardOutcome outcome) {
        if (businessUsageService == null) {
            return;
        }

        String transferId = process == null ? null : process.getId();
        String contractId = firstNonBlank(
                process == null ? null : process.getContractId(),
                auditLog == null ? null : auditLog.getContractId(),
                outcome.contractId());
        String assetId = auditLog == null ? null : auditLog.getAssetId();

        var result = businessUsageService.updateRewardOutcome(
                transferId,
                contractId,
                assetId,
                nodeAddress,
                nodeDid,
                outcome.rewardAmount(),
                outcome.txHash(),
                outcome.status());
        if (result.failed()) {
            monitor.warning("[Business] Failed to sync reward outcome for transfer "
                    + transferId + ": " + result.getFailureDetail());
        }
    }
}
