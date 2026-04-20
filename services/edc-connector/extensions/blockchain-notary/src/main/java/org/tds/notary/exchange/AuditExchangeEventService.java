package org.tds.notary.exchange;

import org.eclipse.edc.spi.monitor.Monitor;
import org.tds.exchange.ExchangeEventRecord;
import org.tds.exchange.ExchangeEventService;
import org.tds.notary.audit.MyBatisAuditService;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * 基于审计库的交换事件日志实现。
 * 每个关键节点都落成 append-only 事件，供前端做时间线和排障页面。
 */
public class AuditExchangeEventService implements ExchangeEventService {
    private final Monitor monitor;
    private final MyBatisAuditService auditService;
    private final boolean enabled;

    public AuditExchangeEventService(Monitor monitor, MyBatisAuditService auditService, boolean enabled) {
        this.monitor = monitor;
        this.auditService = auditService;
        this.enabled = enabled;
    }

    @Override
    public boolean isEnabled() {
        return enabled && auditService != null && auditService.isInitialized();
    }

    @Override
    public void record(ExchangeEventRecord record) {
        if (!isEnabled() || record == null) {
            return;
        }

        normalize(record);
        if (isBlank(record.getEventId())) {
            record.setEventId(UUID.randomUUID().toString());
        }
        if (isBlank(record.getCreateTime())) {
            record.setCreateTime(Instant.now().toString());
        }

        try {
            auditService.insertExchangeEvent(record);
        } catch (Exception exception) {
            monitor.warning("[ExchangeEvent] Failed to persist event "
                    + record.getEventType() + ": " + exception.getMessage());
        }
    }

    @Override
    public ExchangeEventRecord findByEventId(String eventId) {
        if (!isEnabled() || isBlank(eventId)) {
            return null;
        }
        return auditService.findExchangeEventByEventId(eventId);
    }

    @Override
    public int countEvents(String localParticipantId, String negotiationId, String transferId,
            String contractId, String assetId) {
        if (!isEnabled()) {
            return 0;
        }
        return auditService.countExchangeEvents(localParticipantId, negotiationId, transferId, contractId, assetId);
    }

    @Override
    public List<ExchangeEventRecord> findEvents(String localParticipantId, String negotiationId, String transferId,
            String contractId, String assetId, int offset, int limit) {
        if (!isEnabled()) {
            return List.of();
        }
        return auditService.findExchangeEvents(localParticipantId, negotiationId, transferId, contractId, assetId,
                Math.max(0, offset), Math.max(1, limit));
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private void normalize(ExchangeEventRecord record) {
        record.setPhase(defaultBlank(record.getPhase()));
        record.setEventType(defaultBlank(record.getEventType()));
        record.setState(defaultBlank(record.getState()));
        record.setMessage(defaultBlank(record.getMessage()));
        record.setErrorDetail(defaultBlank(record.getErrorDetail()));
        record.setProtocol(defaultBlank(record.getProtocol()));
        record.setNegotiationId(defaultBlank(record.getNegotiationId()));
        record.setTransferId(defaultBlank(record.getTransferId()));
        record.setContractId(defaultBlank(record.getContractId()));
        record.setAssetId(defaultBlank(record.getAssetId()));
        record.setLocalParticipantId(defaultBlank(record.getLocalParticipantId()));
        record.setLocalNodeDid(defaultBlank(record.getLocalNodeDid()));
        record.setLocalConnectorRole(defaultBlank(record.getLocalConnectorRole()));
        record.setCounterPartyId(defaultBlank(record.getCounterPartyId()));
        record.setCounterPartyAddress(defaultBlank(record.getCounterPartyAddress()));
        record.setCallbackAddress(defaultBlank(record.getCallbackAddress()));
        record.setConnectorId(defaultBlank(record.getConnectorId()));
        record.setConnectorName(defaultBlank(record.getConnectorName()));
        record.setPublisherUserId(defaultBlank(record.getPublisherUserId()));
        record.setPublisherOrgId(defaultBlank(record.getPublisherOrgId()));
        record.setOwnerDeptId(defaultBlank(record.getOwnerDeptId()));
        record.setRequesterUserId(defaultBlank(record.getRequesterUserId()));
        record.setRequesterOrgId(defaultBlank(record.getRequesterOrgId()));
        record.setApprovalTicket(defaultBlank(record.getApprovalTicket()));
        record.setUsagePurpose(defaultBlank(record.getUsagePurpose()));
    }

    private String defaultBlank(String value) {
        return value == null ? "" : value;
    }
}
