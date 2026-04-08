package org.tds.warehouse;

import org.eclipse.edc.connector.dataplane.spi.pipeline.PipelineService;
import org.eclipse.edc.runtime.metamodel.annotation.Extension;
import org.eclipse.edc.spi.system.ServiceExtension;
import org.eclipse.edc.spi.system.ServiceExtensionContext;
import org.eclipse.edc.validator.spi.DataAddressValidatorRegistry;
import org.eclipse.edc.validator.spi.ValidationResult;
import org.eclipse.edc.validator.spi.Violation;
import org.tds.notary.TransferAuditService;

import java.util.ArrayList;
import java.util.List;

/**
 * Registers the custom GroupWarehouse source type when the runtime includes an EDC data plane.
 */
@Extension("TDS Warehouse Data Plane Extension")
public class WarehouseDataPlaneExtension implements ServiceExtension {
    private static final String WAREHOUSE_ENABLED = "tds.warehouse.enabled";
    private static final String WAREHOUSE_ALLOW_INLINE = "tds.warehouse.allow.inline";
    private static final String WAREHOUSE_TEMPLATES_FILE = "tds.warehouse.templates.file";
    private static final String WAREHOUSE_DEFAULT_NODE_DID = "tds.warehouse.default.node.did";
    private static final String WAREHOUSE_DEFAULT_TRANSFER_TYPE = "tds.warehouse.default.transfer.type";
    private static final String TOKEN_DEFAULT_NODE_ADDRESS = "tds.token.reward.default.node.address";
    private static final String TOKEN_DEFAULT_NODE_DID = "tds.token.reward.default.node.did";

    @Override
    public String name() {
        return "Group Warehouse Data Plane Extension";
    }

    @Override
    public void initialize(ServiceExtensionContext context) {
        if (!context.getSetting(WAREHOUSE_ENABLED, true)) {
            context.getMonitor().warning("Warehouse integration is disabled.");
            return;
        }

        var templateRegistry = WarehouseTemplateRegistry.load(
                context.getSetting(WAREHOUSE_TEMPLATES_FILE, "conf/warehouse-queries.properties"),
                context.getMonitor());
        var accessControlService = new WarehouseAccessControlService(
                templateRegistry,
                context.getSetting(WAREHOUSE_ALLOW_INLINE, false),
                context.getSetting(WAREHOUSE_DEFAULT_NODE_DID, "did:tds:" + context.getRuntimeId()),
                context.getSetting(WAREHOUSE_DEFAULT_TRANSFER_TYPE, "OUT"),
                context.getSetting(TOKEN_DEFAULT_NODE_ADDRESS, ""),
                context.getSetting(TOKEN_DEFAULT_NODE_DID, "did:tds:" + context.getRuntimeId()));
        var transferAuditService = context.hasService(TransferAuditService.class) ? context.getService(TransferAuditService.class) : null;
        var queryService = new WarehouseQueryService(context.getMonitor(), accessControlService,
                List.of(new JdbcWarehouseQueryExecutor(context.getMonitor()), new HttpWarehouseQueryExecutor()),
                transferAuditService);
        context.registerService(WarehouseQueryService.class, queryService);
        registerDataAddressValidator(context, queryService);

        if (!context.hasService(PipelineService.class)) {
            context.getMonitor().warning("PipelineService is not available. Warehouse query service is registered, but this runtime does not include a data plane yet.");
            return;
        }

        context.getService(PipelineService.class).registerFactory(new WarehouseDataSourceFactory(context.getMonitor(), queryService));
        context.getMonitor().info("Registered GroupWarehouse data source factory.");
    }

    private void registerDataAddressValidator(ServiceExtensionContext context, WarehouseQueryService queryService) {
        if (!context.hasService(DataAddressValidatorRegistry.class)) {
            context.getMonitor().warning("DataAddressValidatorRegistry is not available. GroupWarehouse source validation will only happen during transfer execution.");
            return;
        }

        context.getService(DataAddressValidatorRegistry.class).registerSourceValidator(WarehouseDataSourceFactory.TYPE, dataAddress -> {
            var validation = queryService.validate("warehouse-validator", "warehouse-validator", dataAddress);
            if (validation.succeeded()) {
                return ValidationResult.success();
            }

            var violations = new ArrayList<Violation>();
            validation.getFailureMessages().forEach(message -> violations.add(Violation.violation("dataAddress", message)));
            return ValidationResult.failure(violations);
        });

        context.getMonitor().info("Registered GroupWarehouse source data address validator.");
    }
}
