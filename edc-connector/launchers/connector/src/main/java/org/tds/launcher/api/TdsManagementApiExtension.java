package org.tds.launcher.api;

import org.eclipse.edc.spi.system.ServiceExtension;
import org.eclipse.edc.spi.system.ServiceExtensionContext;
import org.eclipse.edc.web.spi.WebService;
import org.eclipse.edc.web.spi.configuration.ApiContext;
import org.tds.contract.DataContractOnChainService;
import org.tds.core.bcos.BcosClientService;
import org.tds.identity.DidService;
import org.tds.notary.TransferAuditService;
import org.tds.token.TokenRewardService;

public class TdsManagementApiExtension implements ServiceExtension {
    private static final String LOCAL_NODE_DID = "tds.did.local.did";

    @Override
    public String name() {
        return "TDS Management API Extension";
    }

    @Override
    public void initialize(ServiceExtensionContext context) {
        if (!context.hasService(WebService.class)) {
            context.getMonitor().warning("WebService is unavailable, TDS management API will not be registered.");
            return;
        }

        var controller = new TdsManagementApiController(
                context.hasService(BcosClientService.class) ? context.getService(BcosClientService.class) : null,
                context.hasService(DidService.class) ? context.getService(DidService.class) : null,
                context.hasService(DataContractOnChainService.class) ? context.getService(DataContractOnChainService.class) : null,
                context.hasService(TransferAuditService.class) ? context.getService(TransferAuditService.class) : null,
                context.hasService(TokenRewardService.class) ? context.getService(TokenRewardService.class) : null,
                context.getSetting(LOCAL_NODE_DID, "did:tds:local-node"));

        context.getService(WebService.class).registerResource(ApiContext.MANAGEMENT, controller);
        context.getMonitor().info("Registered TDS management API endpoints under the management API context.");
    }
}
