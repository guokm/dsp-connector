package org.tds.notary.exchange;

import org.eclipse.edc.connector.controlplane.transfer.spi.observe.TransferProcessListener;
import org.eclipse.edc.connector.controlplane.transfer.spi.observe.TransferProcessStartedData;
import org.eclipse.edc.connector.controlplane.transfer.spi.types.TransferProcess;
import org.eclipse.edc.spi.monitor.Monitor;
import org.eclipse.edc.spi.types.domain.callback.CallbackAddress;
import org.tds.exchange.ExchangeEventRecord;
import org.tds.exchange.ExchangeEventService;
import org.tds.notary.business.BusinessUsageService;
import org.tds.notary.business.PlatformUsageRecord;

import java.time.Instant;

/**
 * 把 EDC TransferProcess 关键状态转成可追踪事件。
 * 这层只做 append-only 记录，不替代原有审计和业务台账。
 */
public class TransferExchangeEventListener implements TransferProcessListener {
    private final Monitor monitor;
    private final ExchangeEventService exchangeEventService;
    private final BusinessUsageService businessUsageService;
    private final String localParticipantId;
    private final String localNodeDid;

    public TransferExchangeEventListener(Monitor monitor, ExchangeEventService exchangeEventService,
            BusinessUsageService businessUsageService, String localParticipantId, String localNodeDid) {
        this.monitor = monitor;
        this.exchangeEventService = exchangeEventService;
        this.businessUsageService = businessUsageService;
        this.localParticipantId = localParticipantId;
        this.localNodeDid = localNodeDid;
    }

    @Override
    public void initiated(TransferProcess process) {
        record("TRANSFER", "TRANSFER_INITIATED", "INITIATED", "传输已创建，等待后续状态推进。", process, null);
    }

    @Override
    public void requested(TransferProcess process) {
        record("TRANSFER", "TRANSFER_REQUESTED", "REQUESTED", "传输请求已提交到对端。", process, null);
    }

    @Override
    public void startupRequested(TransferProcess process) {
        record("TRANSFER", "TRANSFER_STARTUP_REQUESTED", "STARTUP_REQUESTED", "传输启动已请求。", process, null);
    }

    @Override
    public void startingRequested(TransferProcess process) {
        record("TRANSFER", "TRANSFER_STARTING_REQUESTED", "STARTING_REQUESTED", "传输启动通知已发出。", process, null);
    }

    @Override
    public void started(TransferProcess process, TransferProcessStartedData additionalData) {
        var message = additionalData == null || additionalData.getDataAddress() == null
                ? "传输已开始。"
                : "传输已开始，数据地址别名已分配。";
        record("TRANSFER", "TRANSFER_STARTED", "STARTED", message, process, null);
    }

    @Override
    public void completingRequested(TransferProcess process) {
        record("TRANSFER", "TRANSFER_COMPLETING_REQUESTED", "COMPLETING_REQUESTED", "传输完成通知已发出。", process, null);
    }

    @Override
    public void completed(TransferProcess process) {
        record("TRANSFER", "TRANSFER_COMPLETED", "COMPLETED", "传输已完成。", process, null);
    }

    @Override
    public void terminatingRequested(TransferProcess process) {
        record("TRANSFER", "TRANSFER_TERMINATING_REQUESTED", "TERMINATING_REQUESTED", "传输终止已请求。", process, process.getErrorDetail());
    }

    @Override
    public void terminated(TransferProcess process) {
        record("TRANSFER", "TRANSFER_TERMINATED", "TERMINATED", "传输已终止。", process, process.getErrorDetail());
    }

    @Override
    public void suspended(TransferProcess process) {
        record("TRANSFER", "TRANSFER_SUSPENDED", "SUSPENDED", "传输已挂起。", process, process.getErrorDetail());
    }

    private void record(String phase, String eventType, String state, String message, TransferProcess process, String errorDetail) {
        if (exchangeEventService == null || !exchangeEventService.isEnabled() || process == null) {
            return;
        }

        try {
            var record = new ExchangeEventRecord();
            record.setPhase(phase);
            record.setEventType(eventType);
            record.setState(state);
            record.setMessage(message);
            record.setErrorDetail(defaultBlank(errorDetail));
            record.setProtocol(defaultBlank(process.getProtocol()));
            record.setTransferId(defaultBlank(process.getId()));
            record.setContractId(defaultBlank(process.getContractId()));
            record.setAssetId(defaultBlank(process.getAssetId()));
            record.setLocalParticipantId(defaultBlank(localParticipantId));
            record.setLocalNodeDid(defaultBlank(localNodeDid));
            record.setLocalConnectorRole(process.getType() == null ? "" : process.getType().name());
            record.setCounterPartyAddress(defaultBlank(process.getCounterPartyAddress()));
            record.setCallbackAddress(firstCallback(process.getCallbackAddresses()));
            record.setCreateTime(Instant.now().toString());

            enrichBusinessContext(record, process);
            exchangeEventService.record(record);
        } catch (Exception exception) {
            monitor.warning("[ExchangeEvent] Unable to record transfer event " + eventType + ": " + exception.getMessage());
        }
    }

    private void enrichBusinessContext(ExchangeEventRecord event, TransferProcess process) {
        if (businessUsageService == null || event == null || process == null) {
            return;
        }

        PlatformUsageRecord usage = businessUsageService.findByTransferId(process.getId());
        if (usage == null && process.getContractId() != null && !process.getContractId().isBlank()) {
            usage = businessUsageService.findLatestByContractId(process.getContractId());
        }
        if (usage == null) {
            return;
        }

        event.setAssetId(firstNonBlank(event.getAssetId(), usage.getAssetId()));
        event.setConnectorId(defaultBlank(usage.getConnectorId()));
        event.setConnectorName(defaultBlank(usage.getConnectorName()));
        event.setPublisherUserId(defaultBlank(usage.getPublisherUserId()));
        event.setPublisherOrgId(defaultBlank(usage.getPublisherOrgId()));
        event.setOwnerDeptId(defaultBlank(usage.getOwnerDeptId()));
        event.setRequesterUserId(defaultBlank(usage.getRequesterUserId()));
        event.setRequesterOrgId(defaultBlank(usage.getRequesterOrgId()));
        event.setApprovalTicket(defaultBlank(usage.getApprovalTicket()));
        event.setUsagePurpose(defaultBlank(usage.getUsagePurpose()));
    }

    private String firstCallback(java.util.List<CallbackAddress> callbackAddresses) {
        if (callbackAddresses == null || callbackAddresses.isEmpty()) {
            return "";
        }
        var callback = callbackAddresses.getFirst();
        return callback == null ? "" : defaultBlank(callback.getUri());
    }

    private String firstNonBlank(String... values) {
        for (var value : values) {
            if (value != null && !value.isBlank()) {
                return value;
            }
        }
        return "";
    }

    private String defaultBlank(String value) {
        return value == null ? "" : value;
    }
}
