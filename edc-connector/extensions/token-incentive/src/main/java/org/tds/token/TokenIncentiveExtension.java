package org.tds.token;

import org.eclipse.edc.spi.system.ServiceExtension;
import org.eclipse.edc.spi.system.ServiceExtensionContext;

public class TokenIncentiveExtension implements ServiceExtension {
    @Override
    public String name() {
        return "Blockchain (FISCO BCOS) Token Incentive Extension";
    }

    @Override
    public void initialize(ServiceExtensionContext context) {
        context.getMonitor().info("Initializing Token Incentive (资产清结算) extension...");
        // 此处负责拦截存证成功事件，并调用链上 ERC-20 相似接口释放资金
    }
}
