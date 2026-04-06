package org.tds.notary;

import org.eclipse.edc.spi.monitor.Monitor;
import org.eclipse.edc.spi.result.ServiceResult;
import org.tds.core.bcos.BcosClientService;
import org.tds.notary.audit.AuditLog;
import org.tds.notary.audit.MyBatisAuditService;

/**
 * A small facade that future EDC transfer listeners can call once a transfer is completed.
 * The current build keeps the persistence behavior real, but leaves chain invocation explicit
 * until the generated contract wrapper and transfer hook are wired in.
 */
public class TransferAuditService {
    private final Monitor monitor;
    private final MyBatisAuditService auditService;
    private final boolean auditEnabled;
    private final BcosClientService bcosClientService;
    private final String notaryContractAddress;

    public TransferAuditService(Monitor monitor, MyBatisAuditService auditService, boolean auditEnabled,
            BcosClientService bcosClientService, String notaryContractAddress) {
        this.monitor = monitor;
        this.auditService = auditService;
        this.auditEnabled = auditEnabled;
        this.bcosClientService = bcosClientService;
        this.notaryContractAddress = notaryContractAddress;
    }

    public ServiceResult<AuditLog> recordTransferCompletion(AuditLog auditLog) {
        if (auditLog == null) {
            return ServiceResult.badRequest("Audit log payload is required.");
        }

        if (auditEnabled) {
            try {
                auditService.insertLog(auditLog);
            } catch (Exception e) {
                return ServiceResult.unexpected("Failed to persist audit log: " + e.getMessage());
            }
        }

        if (bcosClientService != null && bcosClientService.isReady() && notaryContractAddress != null && !notaryContractAddress.isBlank()) {
            monitor.warning("Blockchain client is ready, but the notary contract invocation is not implemented yet. Generate the contract wrapper and call completeTransfer here.");
        }

        return ServiceResult.success(auditLog);
    }
}
