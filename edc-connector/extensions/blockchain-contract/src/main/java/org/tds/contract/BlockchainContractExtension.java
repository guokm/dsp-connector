package org.tds.contract;

import org.eclipse.edc.spi.system.ServiceExtension;
import org.eclipse.edc.spi.system.ServiceExtensionContext;

public class BlockchainContractExtension implements ServiceExtension {
    @Override
    public String name() {
        return "Blockchain (FISCO BCOS) Smart Contract Extension";
    }

    @Override
    public void initialize(ServiceExtensionContext context) {
        context.getMonitor().info("Initializing Blockchain Data Contract anchor extension...");
        // 此处挂载状态监听器(State Listener)，拦截 Negotiation 并在链上产生合约凭据
    }
}
