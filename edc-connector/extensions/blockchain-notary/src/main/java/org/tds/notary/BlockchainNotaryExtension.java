package org.tds.notary;

import org.eclipse.edc.connector.controlplane.transfer.spi.observe.TransferProcessObservable;
import org.eclipse.edc.runtime.metamodel.annotation.Extension;
import org.eclipse.edc.spi.system.ServiceExtension;
import org.eclipse.edc.spi.system.ServiceExtensionContext;
import org.tds.contract.DataContractOnChainService;
import org.tds.notary.business.BusinessUsageService;
import org.tds.notary.audit.MyBatisAuditService;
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
        var transferAuditService = new TransferAuditService(context.getMonitor(), auditService, auditEnabled, onChainService, businessUsageService);
        var walletServiceClient = new WalletServiceClient(
                context.getMonitor(),
                context.getSetting(WALLET_ENABLED, true),
                context.getSetting(WALLET_SERVICE_BASE_URL, ""),
                context.getSetting(WALLET_SERVICE_API_KEY, ""),
                Long.parseLong(context.getSetting(WALLET_SERVICE_TIMEOUT_MS, "15000")));
        context.registerService(TransferAuditService.class, transferAuditService);
        context.registerService(BusinessUsageService.class, businessUsageService);
        context.registerService(WalletServiceClient.class, walletServiceClient);
        context.getMonitor().info("Transfer audit service registered.");

        if (context.hasService(TransferProcessObservable.class)) {
            context.getService(TransferProcessObservable.class).registerListener(new TransferAuditListener(context.getMonitor(), transferAuditService));
            context.getMonitor().info("TransferAuditListener registered. Transfer completion will now finalize on-chain audit records.");
        } else {
            context.getMonitor().warning("TransferProcessObservable is unavailable, audit finalization will rely on manual triggers.");
        }
    }
}
