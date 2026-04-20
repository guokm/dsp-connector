package org.tds.warehouse;

import org.eclipse.edc.spi.result.Result;

public interface WarehouseQueryExecutor {
    boolean canHandle(WarehouseExecutionPlan executionPlan);

    Result<WarehouseQueryResult> execute(WarehouseExecutionPlan executionPlan);
}
