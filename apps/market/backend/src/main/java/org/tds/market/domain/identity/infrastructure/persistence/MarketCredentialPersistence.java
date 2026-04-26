package org.tds.market.domain.identity.infrastructure.persistence;

import java.util.Collection;
import java.util.List;
import org.tds.market.domain.model.MarketModels.CredentialSnapshot;

public interface MarketCredentialPersistence {
    List<CredentialSnapshot> credentials();

    List<CredentialSnapshot> credentialsForSubjects(Collection<String> subjectIds);

    void saveCredential(CredentialSnapshot credential);
}
