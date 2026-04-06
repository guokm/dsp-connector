package org.tds.identity;

import org.eclipse.edc.spi.system.ServiceExtension;
import org.eclipse.edc.spi.system.ServiceExtensionContext;

public class BlockchainIdentityExtension implements ServiceExtension {
    @Override
    public String name() {
        return "Blockchain (FISCO BCOS) Identity Extension";
    }

    @Override
    public void initialize(ServiceExtensionContext context) {
        context.getMonitor().info("Initializing FISCO BCOS DID Identity extension...");
        // 此处将接驳 FiscoBcosJavaSDK 初始化 DID 校验逻辑
    }
}
