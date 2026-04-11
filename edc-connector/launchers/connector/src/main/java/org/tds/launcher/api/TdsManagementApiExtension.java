package org.tds.launcher.api;

import org.eclipse.edc.runtime.metamodel.annotation.Extension;
import org.eclipse.edc.runtime.metamodel.annotation.Inject;
import org.eclipse.edc.spi.system.ServiceExtension;
import org.eclipse.edc.spi.system.ServiceExtensionContext;
import org.eclipse.edc.spi.types.TypeManager;
import org.eclipse.edc.web.spi.WebService;
import org.eclipse.edc.web.spi.configuration.ApiContext;
import org.tds.contract.DataContractOnChainService;
import org.tds.core.bcos.BcosClientService;
import org.tds.directory.NodeDirectoryService;
import org.tds.identity.DidService;
import org.tds.notary.TransferAuditService;
import org.tds.notary.business.BusinessUsageService;
import org.tds.token.TokenRewardService;
import org.tds.warehouse.WarehouseTemplateService;
import org.tds.wallet.client.WalletServiceClient;

@Extension("TDS Management API Extension")
public class TdsManagementApiExtension implements ServiceExtension {
    private static final String LOCAL_NODE_DID = "tds.did.local.did";
    private static final String LOCAL_NODE_PUBLIC_KEY = "tds.did.local.publicKeyBase64";
    private static final String LOCAL_NODE_ENDPOINT = "tds.did.local.serviceEndpoint";
    private static final String TOKEN_ENABLED = "tds.token.enabled";

    @Inject(required = false)
    private WebService webService;

    @Inject(required = false)
    private TypeManager typeManager;

    @Override
    public String name() {
        return "TDS Management API Extension";
    }

    @Override
    public void initialize(ServiceExtensionContext context) {
        if (webService == null) {
            context.getMonitor().warning("WebService is unavailable, TDS management API will not be registered.");
            return;
        }

        var controller = new TdsManagementApiController(
                () -> context.hasService(BcosClientService.class) ? context.getService(BcosClientService.class) : null,
                () -> context.hasService(DidService.class) ? context.getService(DidService.class) : null,
                () -> context.hasService(DataContractOnChainService.class) ? context.getService(DataContractOnChainService.class) : null,
                () -> context.hasService(TransferAuditService.class) ? context.getService(TransferAuditService.class) : null,
                () -> context.hasService(BusinessUsageService.class) ? context.getService(BusinessUsageService.class) : null,
                () -> context.hasService(TokenRewardService.class) ? context.getService(TokenRewardService.class) : null,
                () -> context.hasService(NodeDirectoryService.class) ? context.getService(NodeDirectoryService.class) : null,
                () -> context.hasService(WarehouseTemplateService.class) ? context.getService(WarehouseTemplateService.class) : null,
                () -> context.hasService(WalletServiceClient.class) ? context.getService(WalletServiceClient.class) : null,
                context.getSetting(TOKEN_ENABLED, false),
                context.getSetting(LOCAL_NODE_DID, "did:tds:local-node"),
                context.getSetting(LOCAL_NODE_PUBLIC_KEY, ""),
                context.getSetting(LOCAL_NODE_ENDPOINT, ""),
                typeManager);

        webService.registerResource(ApiContext.MANAGEMENT, controller);
        context.getMonitor().info("Registered TDS management API endpoints under the management API context.");
    }
}
