package org.tds.market.domain.account.infrastructure.persistence;

import java.util.List;
import org.tds.market.domain.model.MarketModels.AuthSession;
import org.tds.market.domain.model.MarketModels.PlatformAccount;
import org.tds.market.domain.model.MarketModels.SubjectContext;

public interface MarketAuthPersistence {
    PlatformAccount accountById(String accountId);

    AuthSession sessionByToken(String token);

    List<SubjectContext> contexts(String accountId);

    void saveAccount(PlatformAccount account);

    void saveSession(AuthSession session);

    void saveSubjectContext(String accountId, SubjectContext context);
}
