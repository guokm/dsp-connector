package org.tds.core;

import org.eclipse.edc.runtime.metamodel.annotation.Extension;
import org.eclipse.edc.spi.system.ServiceExtension;
import org.eclipse.edc.spi.system.ServiceExtensionContext;
import org.tds.core.bcos.BcosClientService;

@Extension("TDS Blockchain Core Extension")
public class BcosCoreExtension implements ServiceExtension {
    private static final String CHAIN_MASTER_ENABLED = "tds.chain.master.enabled";
    private static final String BLOCKCHAIN_ENABLED = "tds.blockchain.enabled";
    private static final String RPC_NODE = "tds.blockchain.rpc.node";
    private static final String BLOCKCHAIN_GROUP = "tds.blockchain.group";
    private static final String CERT_PATH = "tds.blockchain.cert.path";
    private static final String ACCOUNT_KEYSTORE_DIR = "tds.blockchain.account.keystore-dir";
    private static final String ACCOUNT_FILE = "tds.blockchain.account.file";
    private static final String SM_CRYPTO = "tds.blockchain.sm-crypto";

    private BcosClientService bcosClientService;

    @Override
    public String name() {
        return "Blockchain (FISCO BCOS) Global Core Context Extension";
    }

    @Override
    public void initialize(ServiceExtensionContext context) {
        context.getMonitor().info("Initializing FISCO BCOS Core Global RPC Channel...");

        bcosClientService = new BcosClientService();
        context.registerService(BcosClientService.class, bcosClientService);

        boolean masterEnabled = context.getSetting(CHAIN_MASTER_ENABLED, false);
        boolean blockchainEnabled = context.getSetting(BLOCKCHAIN_ENABLED, true);
        if (!masterEnabled || !blockchainEnabled) {
            bcosClientService.markDisabled();
            context.getMonitor().warning("FISCO BCOS support is disabled. Set tds.chain.master.enabled=true to enable the full blockchain pipeline.");
            return;
        }

        var rpcNode = context.getSetting(RPC_NODE, "127.0.0.1:20200");
        var group = context.getSetting(BLOCKCHAIN_GROUP, "group0");
        var certPath = context.getSetting(CERT_PATH, "conf/certs");
        var keyStoreDir = context.getSetting(ACCOUNT_KEYSTORE_DIR, certPath);
        var accountFile = context.getSetting(ACCOUNT_FILE, "");
        var smCrypto = context.getSetting(SM_CRYPTO, false);

        try {
            bcosClientService.init(rpcNode, certPath, keyStoreDir, accountFile, group, smCrypto);
            context.getMonitor().info("FISCO BCOS client is ready for group " + group + " via " + rpcNode + ".");
        } catch (Exception e) {
            bcosClientService.markInitializationFailure(e.getMessage());
            context.getMonitor().severe("Unable to initialize FISCO BCOS client: " + e.getMessage());
        }
    }
}
