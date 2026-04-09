package org.tds.warehouse;

import org.eclipse.edc.spi.monitor.Monitor;
import org.eclipse.edc.spi.result.Result;
import org.eclipse.edc.spi.types.domain.DataAddress;
import org.tds.notary.TransferAuditService;

import java.util.List;

public class WarehouseQueryService {
    private final Monitor monitor;
    private final WarehouseAccessControlService accessControlService;
    private final List<WarehouseQueryExecutor> executors;
    private final TransferAuditService transferAuditService;

    public WarehouseQueryService(Monitor monitor, WarehouseAccessControlService accessControlService,
            List<WarehouseQueryExecutor> executors, TransferAuditService transferAuditService) {
        this.monitor = monitor;
        this.accessControlService = accessControlService;
        this.executors = List.copyOf(executors);
        this.transferAuditService = transferAuditService;
    }

    public Result<WarehouseExecutionPlan> validate(String requestId, String assetId, DataAddress sourceDataAddress) {
        var planResult = accessControlService.resolvePlan(requestId, assetId, sourceDataAddress);
        if (planResult.failed()) {
            return planResult;
        }

        var plan = planResult.getContent();
        var executor = resolveExecutor(plan);
        if (executor == null) {
            return Result.failure("No warehouse executor is available for mode " + plan.mode() + ".");
        }

        return planResult;
    }

    public Result<WarehouseQueryResult> execute(String requestId, String assetId, DataAddress sourceDataAddress) {
        var planResult = validate(requestId, assetId, sourceDataAddress);
        if (planResult.failed()) {
            return Result.failure(planResult.getFailureMessages());
        }

        var plan = planResult.getContent();
        var executor = resolveExecutor(plan);
        var executionResult = executor.execute(plan);
        if (executionResult.failed()) {
            return executionResult;
        }

        var queryResult = executionResult.getContent();
        var auditedInputStream = new AuditedWarehouseInputStream(queryResult.inputStream(), transferAuditService, requestId, queryResult,
                queryResult.closeAction() == null ? () -> {
                } : queryResult.closeAction());

        monitor.info("Warehouse query prepared for asset " + assetId + " using mode " + plan.mode() + ".");
        return Result.success(new WarehouseQueryResult(auditedInputStream, queryResult.assetId(), queryResult.fileName(), queryResult.mediaType(),
                queryResult.rawQuery(), queryResult.nodeDid(), queryResult.transferType(),
                queryResult.rewardNodeAddress(), queryResult.rewardNodeDid(),
                queryResult.connectorId(), queryResult.connectorName(),
                queryResult.publisherUserId(), queryResult.publisherOrgId(), queryResult.ownerDeptId(), () -> {
                }));
    }

    private WarehouseQueryExecutor resolveExecutor(WarehouseExecutionPlan executionPlan) {
        return executors.stream().filter(executor -> executor.canHandle(executionPlan)).findFirst().orElse(null);
    }
}
