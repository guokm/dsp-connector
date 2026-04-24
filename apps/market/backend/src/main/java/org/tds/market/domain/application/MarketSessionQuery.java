package org.tds.market.domain.application;

import org.tds.market.domain.model.MarketModels.AuthSession;

public interface MarketSessionQuery {
    AuthSession sessionByToken(String token);
}
