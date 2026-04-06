package org.tds.notary;

import org.eclipse.edc.spi.system.ServiceExtension;
import org.eclipse.edc.spi.system.ServiceExtensionContext;
import org.tds.notary.audit.MyBatisAuditService;
import org.tds.core.bcos.BcosClientService;

public class BlockchainNotaryExtension implements ServiceExtension {
    private static final String AUDIT_ENABLED = "tds.audit.enabled";
    private static final String AUDIT_DB_URL = "tds.audit.db.url";
    private static final String AUDIT_DB_USER = "tds.audit.db.user";
    private static final String AUDIT_DB_PASS = "tds.audit.db.pass";
    private static final String NOTARY_CONTRACT_ADDRESS = "tds.blockchain.contract.notary.address";

    private MyBatisAuditService auditService;

    @Override
    public String name() {
        return "Blockchain (FISCO BCOS) Transfer Notary Extension";
    }

    @Override
    public void initialize(ServiceExtensionContext context) {
        context.getMonitor().info("Initializing Transfer Notary (存证) with FISCO BCOS & MyBatis Logger...");

        var auditEnabled = context.getSetting(AUDIT_ENABLED, false);
        if (auditEnabled) {
            auditService = new MyBatisAuditService();
            var jdbcUrl = context.getSetting(AUDIT_DB_URL, "jdbc:mysql://127.0.0.1:3306/tds_audit?useSSL=false");
            var user = context.getSetting(AUDIT_DB_USER, "root");
            var pass = context.getSetting(AUDIT_DB_PASS, "123456");
            auditService.init(jdbcUrl, user, pass);
            context.getMonitor().info("MyBatis audit persistence is enabled.");
        } else {
            context.getMonitor().warning("Audit persistence is disabled. Set tds.audit.enabled=true after preparing MySQL.");
        }

        BcosClientService bcosClientService = null;
        if (context.hasService(BcosClientService.class)) {
            bcosClientService = context.getService(BcosClientService.class);
        }

        if (bcosClientService == null || !bcosClientService.isReady()) {
            context.getMonitor().warning("Blockchain client is not ready. Transfer auditing will run without on-chain anchoring until certificates and contracts are configured.");
        }

        var notaryContractAddress = context.getSetting(NOTARY_CONTRACT_ADDRESS, "");
        var transferAuditService = new TransferAuditService(context.getMonitor(), auditService, auditEnabled, bcosClientService, notaryContractAddress);
        context.registerService(TransferAuditService.class, transferAuditService);
        context.getMonitor().info("Transfer audit service registered. Connect a real transfer completion hook to call it.");
    }
}
