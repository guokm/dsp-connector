package org.tds.launcher.api;

import org.eclipse.edc.spi.EdcException;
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
import org.tds.exchange.ExchangeEventService;
import org.tds.identity.DidService;
import org.tds.identity.client.IdentityServiceClient;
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
    private static final String PARTICIPANT_ID = "edc.participant.id";
    private static final String TOKEN_ENABLED = "tds.token.enabled";
    private static final String LEGACY_API_KEY = "edc.api.auth.key";
    private static final String MANAGEMENT_AUTH_TYPE = "web.http.management.auth.type";
    private static final String MANAGEMENT_AUTH_CONTEXT = "web.http.management.auth.context";
    private static final String MANAGEMENT_AUTH_JWKS_URL = "web.http.management.auth.dac.key.url";
    private static final String MANAGEMENT_AUTH_AUDIENCE = "web.http.management.auth.dac.audience";
    private static final String PROTOCOL_IDENTITY_MODE = "tds.identity.protocol.mode";
    private static final String IDENTITY_BOOTSTRAP_STRICT = "tds.identity.bootstrap.strict";
    private static final String BUSINESS_AUTH_ENABLED = "tds.identity.business-auth.enabled";
    private static final String BUSINESS_AUTH_MODE = "tds.identity.business-auth.mode";
    private static final String BUSINESS_AUTH_ISSUER = "tds.identity.business-auth.issuer";
    private static final String BUSINESS_AUTH_JWKS_URL = "tds.identity.business-auth.jwks-url";
    private static final String BUSINESS_AUTH_SKIP_PATHS = "tds.identity.business-auth.skip-paths";
    private static final String BUSINESS_AUTH_USER_HEADER = "tds.identity.business-auth.user-header";
    private static final String BUSINESS_AUTH_ORG_HEADER = "tds.identity.business-auth.org-header";
    private static final String BUSINESS_AUTH_ROLES_HEADER = "tds.identity.business-auth.roles-header";
    private static final String BUSINESS_AUTH_CONNECTOR_HEADER = "tds.identity.business-auth.connector-header";
    private static final String BUSINESS_AUTH_API_KEY_HEADER = "tds.identity.business-auth.api-key-header";
    private static final String BUSINESS_AUTH_API_KEY = "tds.identity.business-auth.api-key";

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

        var businessAuthConfiguration = BusinessAuthConfiguration.of(
                context.getSetting(BUSINESS_AUTH_ENABLED, false),
                context.getSetting(BUSINESS_AUTH_MODE, "none"),
                context.getSetting(BUSINESS_AUTH_ISSUER, ""),
                context.getSetting(BUSINESS_AUTH_JWKS_URL, ""),
                context.getSetting(BUSINESS_AUTH_USER_HEADER, "X-TDS-Auth-User"),
                context.getSetting(BUSINESS_AUTH_ORG_HEADER, "X-TDS-Auth-Org"),
                context.getSetting(BUSINESS_AUTH_ROLES_HEADER, "X-TDS-Auth-Roles"),
                context.getSetting(BUSINESS_AUTH_CONNECTOR_HEADER, "X-TDS-Auth-Connector"),
                context.getSetting(BUSINESS_AUTH_API_KEY_HEADER, "X-TDS-Business-Key"),
                context.getSetting(BUSINESS_AUTH_API_KEY, ""),
                context.getSetting(BUSINESS_AUTH_SKIP_PATHS, "/tds/status"));

        if (businessAuthConfiguration.isActive() && !businessAuthConfiguration.isSupportedMode()) {
            throw new EdcException("Unsupported tds.identity.business-auth.mode: " + businessAuthConfiguration.mode()
                    + ", supported values are header | api-key");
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
                () -> context.hasService(IdentityServiceClient.class) ? context.getService(IdentityServiceClient.class) : null,
                () -> context.hasService(ExchangeEventService.class) ? context.getService(ExchangeEventService.class) : null,
                context.getSetting(TOKEN_ENABLED, false),
                context.getSetting(PARTICIPANT_ID, "tds-local-participant"),
                context.getSetting(LOCAL_NODE_DID, "did:tds:local-node"),
                context.getSetting(LOCAL_NODE_PUBLIC_KEY, ""),
                context.getSetting(LOCAL_NODE_ENDPOINT, ""),
                resolveManagementAuthMode(context),
                context.getSetting(MANAGEMENT_AUTH_CONTEXT, ""),
                context.getSetting(MANAGEMENT_AUTH_JWKS_URL, ""),
                context.getSetting(MANAGEMENT_AUTH_AUDIENCE, ""),
                context.getSetting(PROTOCOL_IDENTITY_MODE, "iam-mock"),
                context.getSetting(IDENTITY_BOOTSTRAP_STRICT, false),
                businessAuthConfiguration.enabled(),
                businessAuthConfiguration.mode(),
                businessAuthConfiguration.issuer(),
                businessAuthConfiguration.jwksUrl(),
                businessAuthConfiguration.userHeader(),
                businessAuthConfiguration.orgHeader(),
                businessAuthConfiguration.rolesHeader(),
                businessAuthConfiguration.connectorHeader(),
                businessAuthConfiguration.apiKeyHeader(),
                businessAuthConfiguration.skipPaths(),
                typeManager);

        webService.registerResource(ApiContext.MANAGEMENT, controller);
        if (businessAuthConfiguration.isActive()) {
            webService.registerDynamicResource(ApiContext.MANAGEMENT, TdsManagementApiController.class,
                    new BusinessAuthRequestFilter(businessAuthConfiguration));
            context.getMonitor().info("Registered business auth filter for /tds/* endpoints using mode "
                    + businessAuthConfiguration.normalizedMode());
        }
        context.getMonitor().info("Registered TDS management API endpoints under the management API context.");
    }

    private String resolveManagementAuthMode(ServiceExtensionContext context) {
        var configuredType = context.getSetting(MANAGEMENT_AUTH_TYPE, "");
        if (configuredType != null && !configuredType.isBlank()) {
            return configuredType;
        }
        var legacyApiKey = context.getSetting(LEGACY_API_KEY, "");
        return legacyApiKey == null || legacyApiKey.isBlank() ? "none" : "legacy-api-key";
    }
}
