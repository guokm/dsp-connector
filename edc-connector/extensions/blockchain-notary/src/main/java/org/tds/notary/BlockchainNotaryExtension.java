package org.tds.notary;

import org.eclipse.edc.connector.controlplane.contract.spi.negotiation.observe.ContractNegotiationObservable;
import org.eclipse.edc.connector.controlplane.transfer.spi.observe.TransferProcessObservable;
import org.eclipse.edc.runtime.metamodel.annotation.Extension;
import org.eclipse.edc.spi.system.ServiceExtension;
import org.eclipse.edc.spi.system.ServiceExtensionContext;
import org.tds.contract.ContractExchangeEventListener;
import org.tds.exchange.ExchangeEventService;
import org.tds.contract.DataContractOnChainService;
import org.tds.directory.NodeDirectoryService;
import org.tds.notary.business.BusinessUsageService;
import org.tds.notary.audit.MyBatisAuditService;
import org.tds.notary.exchange.AuditExchangeEventService;
import org.tds.notary.exchange.TransferExchangeEventListener;
import org.tds.warehouse.WarehouseTemplateRegistry;
import org.tds.warehouse.WarehouseTemplateService;
import org.tds.wallet.client.WalletServiceClient;

@Extension("TDS Blockchain Notary Extension")
public class BlockchainNotaryExtension implements ServiceExtension {
    private static final String AUDIT_ENABLED = "tds.audit.enabled";
    private static final String AUDIT_DB_URL = "tds.audit.db.url";
    private static final String AUDIT_DB_USER = "tds.audit.db.user";
    private static final String AUDIT_DB_PASS = "tds.audit.db.pass";
    private static final String WALLET_ENABLED = "tds.wallet.enabled";
    private static final String WALLET_SERVICE_BASE_URL = "tds.wallet.service.base-url";
    private static final String WALLET_SERVICE_API_KEY = "tds.wallet.service.api-key";
    private static final String WALLET_SERVICE_TIMEOUT_MS = "tds.wallet.service.timeout.ms";
    private static final String WAREHOUSE_TEMPLATES_FILE = "tds.warehouse.templates.file";
    private static final String LOCAL_NODE_DID = "tds.did.local.did";
    private static final String PARTICIPANT_ID = "edc.participant.id";
    private MyBatisAuditService auditService;

    @Override
    public String name() {
        return "Blockchain (FISCO BCOS) Transfer Notary Extension";
    }

    @Override
    public void initialize(ServiceExtensionContext context) {
        context.getMonitor().info("Initializing Transfer Notary (存证) with FISCO BCOS & MyBatis Logger...");

        boolean auditEnabled = context.getSetting(AUDIT_ENABLED, false);
        if (auditEnabled) {
            auditService = new MyBatisAuditService();
            var jdbcUrl = context.getSetting(AUDIT_DB_URL, "jdbc:mysql://127.0.0.1:3306/tds_audit?useSSL=false");
            var user = context.getSetting(AUDIT_DB_USER, "root");
            var pass = context.getSetting(AUDIT_DB_PASS, "CHANGE_ME_BEFORE_DEPLOY");
            try {
                auditService.init(jdbcUrl, user, pass);
                context.getMonitor().info("MyBatis audit persistence is enabled.");
            } catch (Exception e) {
                auditEnabled = false;
                auditService = null;
                context.getMonitor().warning("Audit DB initialization failed, audit persistence will be disabled for this run: " + e.getMessage());
            }
        } else {
            context.getMonitor().warning("Audit persistence is disabled. Set tds.audit.enabled=true after preparing MySQL.");
        }

        DataContractOnChainService onChainService = context.hasService(DataContractOnChainService.class)
                ? context.getService(DataContractOnChainService.class)
                : null;
        var businessUsageService = new BusinessUsageService(context.getMonitor(), auditService, auditEnabled);
        var exchangeEventService = new AuditExchangeEventService(context.getMonitor(), auditService, auditEnabled);
        var transferAuditService = new TransferAuditService(context.getMonitor(), auditService, auditEnabled, onChainService, businessUsageService);
        var nodeDirectoryService = new NodeDirectoryService(context.getMonitor(), auditService, auditEnabled);
        var warehouseTemplateService = new WarehouseTemplateService(
                context.getMonitor(),
                auditService,
                auditEnabled,
                WarehouseTemplateRegistry.load(
                        context.getSetting(WAREHOUSE_TEMPLATES_FILE, "conf/warehouse-queries.properties"),
                        context.getMonitor()));
        warehouseTemplateService.bootstrapDefaultsIfEmpty();
        var walletEnabled = getBooleanSetting(context, WALLET_ENABLED, "TDS_WALLET_ENABLED", true);
        var walletServiceBaseUrl = getStringSetting(context, WALLET_SERVICE_BASE_URL, "TDS_WALLET_SERVICE_BASE_URL", "");
        var walletServiceApiKey = getStringSetting(context, WALLET_SERVICE_API_KEY, "TDS_WALLET_SERVICE_API_KEY", "");
        var walletServiceTimeoutMs = getLongSetting(context, WALLET_SERVICE_TIMEOUT_MS, "TDS_WALLET_SERVICE_TIMEOUT_MS", 15000L);
        if (walletEnabled) {
            context.getMonitor().info("Wallet service integration enabled, baseUrl=" + (walletServiceBaseUrl.isBlank() ? "<blank>" : walletServiceBaseUrl));
        }
        var walletServiceClient = new WalletServiceClient(
                context.getMonitor(),
                walletEnabled,
                walletServiceBaseUrl,
                walletServiceApiKey,
                walletServiceTimeoutMs);
        context.registerService(TransferAuditService.class, transferAuditService);
        context.registerService(BusinessUsageService.class, businessUsageService);
        context.registerService(ExchangeEventService.class, exchangeEventService);
        context.registerService(NodeDirectoryService.class, nodeDirectoryService);
        context.registerService(WarehouseTemplateService.class, warehouseTemplateService);
        context.registerService(WalletServiceClient.class, walletServiceClient);
        context.getMonitor().info("Transfer audit service registered.");

        if (context.hasService(TransferProcessObservable.class)) {
            context.getService(TransferProcessObservable.class).registerListener(new TransferAuditListener(context.getMonitor(), transferAuditService));
            context.getService(TransferProcessObservable.class).registerListener(new TransferExchangeEventListener(
                    context.getMonitor(),
                    exchangeEventService,
                    businessUsageService,
                    context.getSetting(PARTICIPANT_ID, "tds-local-participant"),
                    context.getSetting(LOCAL_NODE_DID, "did:tds:local-node")));
            context.getMonitor().info("TransferAuditListener registered. Transfer completion will now finalize on-chain audit records.");
        } else {
            context.getMonitor().warning("TransferProcessObservable is unavailable, audit finalization will rely on manual triggers.");
        }

        if (context.hasService(ContractNegotiationObservable.class)) {
            context.getService(ContractNegotiationObservable.class).registerListener(new ContractExchangeEventListener(
                    context.getMonitor(),
                    exchangeEventService,
                    context.getSetting(PARTICIPANT_ID, "tds-local-participant"),
                    context.getSetting(LOCAL_NODE_DID, "did:tds:local-node")));
            context.getMonitor().info("ContractExchangeEventListener registered. Negotiation milestones will be written into exchange_event_log.");
        } else {
            context.getMonitor().warning("ContractNegotiationObservable is unavailable, exchange negotiation trace will be skipped.");
        }
    }

    private boolean getBooleanSetting(ServiceExtensionContext context, String setting, String envVar, boolean defaultValue) {
        var envValue = System.getenv(envVar);
        if (envValue != null && !envValue.isBlank()) {
            return Boolean.parseBoolean(envValue);
        }
        return context.getSetting(setting, defaultValue);
    }

    private String getStringSetting(ServiceExtensionContext context, String setting, String envVar, String defaultValue) {
        var envValue = System.getenv(envVar);
        if (envValue != null && !envValue.isBlank()) {
            return envValue.trim();
        }
        return context.getSetting(setting, defaultValue);
    }

    private long getLongSetting(ServiceExtensionContext context, String setting, String envVar, long defaultValue) {
        var envValue = System.getenv(envVar);
        if (envValue != null && !envValue.isBlank()) {
            try {
                return Long.parseLong(envValue.trim());
            } catch (NumberFormatException ignored) {
                context.getMonitor().warning("Invalid " + envVar + " value: " + envValue + ", falling back to configured timeout.");
            }
        }
        return Long.parseLong(context.getSetting(setting, Long.toString(defaultValue)));
    }
}
