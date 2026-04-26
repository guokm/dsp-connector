package org.tds.market.domain.order.infrastructure.persistence;

import java.util.Collection;
import java.util.List;
import org.tds.market.domain.model.MarketModels.MarketOrder;
import org.tds.market.domain.model.MarketModels.OutboxEvent;

public interface MarketOrderPersistence {
    MarketOrder orderById(String orderId);

    List<MarketOrder> orders(String keyword);

    List<MarketOrder> ordersForAccount(String accountId, Collection<String> contextOrgIds, String keyword);

    List<MarketOrder> deliveredOrdersForAccount(String accountId, Collection<String> contextOrgIds);

    void saveOrder(MarketOrder order);

    List<OutboxEvent> outboxEvents();

    boolean outboxExists(String commandKey);

    OutboxEvent outboxByCommandKey(String commandKey);

    void saveOutbox(OutboxEvent event);
}
