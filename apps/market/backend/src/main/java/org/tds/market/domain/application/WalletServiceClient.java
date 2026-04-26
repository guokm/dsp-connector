package org.tds.market.domain.application;

import java.util.List;
import org.tds.market.domain.model.MarketModels.WalletProjection;

public interface WalletServiceClient {
    List<WalletProjection> walletProjections();
}
