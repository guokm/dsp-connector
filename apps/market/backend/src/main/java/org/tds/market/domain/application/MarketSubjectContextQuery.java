package org.tds.market.domain.application;

import java.util.List;
import org.tds.market.domain.model.MarketModels.SubjectContext;

public interface MarketSubjectContextQuery {
    List<SubjectContext> contexts(String accountId);
}
