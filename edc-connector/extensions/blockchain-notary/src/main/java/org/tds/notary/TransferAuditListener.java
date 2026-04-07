package org.tds.notary;

import org.eclipse.edc.connector.controlplane.transfer.spi.observe.TransferProcessListener;
import org.eclipse.edc.connector.controlplane.transfer.spi.types.TransferProcess;
import org.eclipse.edc.spi.monitor.Monitor;

public class TransferAuditListener implements TransferProcessListener {
    private final Monitor monitor;
    private final TransferAuditService transferAuditService;

    public TransferAuditListener(Monitor monitor, TransferAuditService transferAuditService) {
        this.monitor = monitor;
        this.transferAuditService = transferAuditService;
    }

    @Override
    public void completed(TransferProcess process) {
        var result = transferAuditService.finalizeTransfer(process.getId(), process.getCorrelationId(), process.getContractId());
        if (result.failed()) {
            monitor.warning("[Audit] Unable to finalize transfer completion for process " + process.getId()
                    + ": " + result.getFailureDetail());
        }
    }

    @Override
    public void terminated(TransferProcess process) {
        transferAuditService.markTransferFailed(process.getId(), process.getCorrelationId(), process.getContractId(), process.getErrorDetail());
    }

    @Override
    public void suspended(TransferProcess process) {
        transferAuditService.markTransferFailed(process.getId(), process.getCorrelationId(), process.getContractId(),
                process.getErrorDetail() == null ? "Transfer suspended" : process.getErrorDetail());
    }
}
