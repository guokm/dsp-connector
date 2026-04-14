package org.tds.contract;

import org.eclipse.edc.connector.controlplane.contract.spi.negotiation.observe.ContractNegotiationListener;
import org.eclipse.edc.connector.controlplane.contract.spi.types.offer.ContractOffer;
import org.eclipse.edc.connector.controlplane.contract.spi.types.negotiation.ContractNegotiation;
import org.eclipse.edc.spi.monitor.Monitor;
import org.eclipse.edc.spi.types.domain.callback.CallbackAddress;
import org.tds.exchange.ExchangeEventRecord;
import org.tds.exchange.ExchangeEventService;

import java.time.Instant;

/**
 * 记录合同谈判的关键状态，便于业务页面查看完整谈判时间线。
 */
public class ContractExchangeEventListener implements ContractNegotiationListener {
    private final Monitor monitor;
    private final ExchangeEventService exchangeEventService;
    private final String localParticipantId;
    private final String localNodeDid;

    public ContractExchangeEventListener(Monitor monitor, ExchangeEventService exchangeEventService,
            String localParticipantId, String localNodeDid) {
        this.monitor = monitor;
        this.exchangeEventService = exchangeEventService;
        this.localParticipantId = localParticipantId;
        this.localNodeDid = localNodeDid;
    }

    @Override
    public void initiated(ContractNegotiation negotiation) {
        record("NEGOTIATION_INITIATED", "INITIATED", "谈判已创建。", negotiation);
    }

    @Override
    public void requested(ContractNegotiation negotiation) {
        record("NEGOTIATION_REQUESTED", "REQUESTED", "谈判请求已发出或已收到。", negotiation);
    }

    @Override
    public void offered(ContractNegotiation negotiation) {
        record("NEGOTIATION_OFFERED", "OFFERED", "对端已返回 Offer。", negotiation);
    }

    @Override
    public void accepted(ContractNegotiation negotiation) {
        record("NEGOTIATION_ACCEPTED", "ACCEPTED", "Provider 已接受谈判。", negotiation);
    }

    @Override
    public void agreed(ContractNegotiation negotiation) {
        record("NEGOTIATION_AGREED", "AGREED", "Provider 已达成合同一致。", negotiation);
    }

    @Override
    public void verified(ContractNegotiation negotiation) {
        record("NEGOTIATION_VERIFIED", "VERIFIED", "Consumer 已完成合同校验。", negotiation);
    }

    @Override
    public void finalized(ContractNegotiation negotiation) {
        record("NEGOTIATION_FINALIZED", "FINALIZED", "谈判已完成，可进入传输阶段。", negotiation);
    }

    @Override
    public void terminated(ContractNegotiation negotiation) {
        record("NEGOTIATION_TERMINATED", "TERMINATED", "谈判已终止。", negotiation);
    }

    private void record(String eventType, String state, String message, ContractNegotiation negotiation) {
        if (exchangeEventService == null || !exchangeEventService.isEnabled() || negotiation == null) {
            return;
        }

        try {
            var record = new ExchangeEventRecord();
            record.setPhase("NEGOTIATION");
            record.setEventType(eventType);
            record.setState(state);
            record.setMessage(message);
            record.setErrorDetail(defaultBlank(negotiation.getErrorDetail()));
            record.setProtocol(defaultBlank(negotiation.getProtocol()));
            record.setNegotiationId(defaultBlank(negotiation.getId()));
            record.setContractId(resolveContractId(negotiation));
            record.setAssetId(resolveAssetId(negotiation));
            record.setLocalParticipantId(defaultBlank(localParticipantId));
            record.setLocalNodeDid(defaultBlank(localNodeDid));
            record.setLocalConnectorRole(negotiation.getType() == null ? "" : negotiation.getType().name());
            record.setCounterPartyId(defaultBlank(negotiation.getCounterPartyId()));
            record.setCounterPartyAddress(defaultBlank(negotiation.getCounterPartyAddress()));
            record.setCallbackAddress(firstCallback(negotiation.getCallbackAddresses()));
            record.setCreateTime(Instant.now().toString());
            exchangeEventService.record(record);
        } catch (Exception exception) {
            monitor.warning("[ExchangeEvent] Unable to record negotiation event " + eventType + ": " + exception.getMessage());
        }
    }

    private String resolveContractId(ContractNegotiation negotiation) {
        if (negotiation.getContractAgreement() != null && negotiation.getContractAgreement().getId() != null) {
            return negotiation.getContractAgreement().getId();
        }
        return "";
    }

    private String resolveAssetId(ContractNegotiation negotiation) {
        if (negotiation.getContractAgreement() != null && negotiation.getContractAgreement().getAssetId() != null) {
            return negotiation.getContractAgreement().getAssetId();
        }
        ContractOffer offer = negotiation.getContractOffers() == null || negotiation.getContractOffers().isEmpty()
                ? null
                : negotiation.getLastContractOffer();
        return offer == null || offer.getAssetId() == null ? "" : offer.getAssetId();
    }

    private String firstCallback(java.util.List<CallbackAddress> callbackAddresses) {
        if (callbackAddresses == null || callbackAddresses.isEmpty()) {
            return "";
        }
        var callback = callbackAddresses.getFirst();
        return callback == null ? "" : defaultBlank(callback.getUri());
    }

    private String defaultBlank(String value) {
        return value == null ? "" : value;
    }
}
