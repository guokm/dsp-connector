package org.tds.market.domain.order.infrastructure.persistence;

import java.util.Collection;
import java.util.List;
import org.tds.market.domain.model.MarketModels.AuditRecord;
import org.tds.market.domain.model.MarketModels.BillingRecord;
import org.tds.market.domain.model.MarketModels.DeliveryRecord;
import org.tds.market.domain.model.MarketModels.ExchangeExecution;
import org.tds.market.domain.model.MarketModels.IdempotencyRecord;
import org.tds.market.domain.model.MarketModels.RetryTask;
import org.tds.market.domain.model.MarketModels.StsGrantSnapshot;

public interface MarketFlowPersistence {
    IdempotencyRecord idempotencyByKey(String key);

    void saveIdempotency(IdempotencyRecord record);

    StsGrantSnapshot stsGrantById(String grantId);

    StsGrantSnapshot activeGrantByOrderId(String orderId);

    List<StsGrantSnapshot> stsGrants();

    List<StsGrantSnapshot> stsGrantsForAccount(String accountId, Collection<String> contextOrgIds);

    void saveStsGrant(StsGrantSnapshot grant);

    ExchangeExecution exchangeByOrderId(String orderId);

    void saveExchange(ExchangeExecution execution);

    boolean billingExists(String orderId);

    List<BillingRecord> billings(String keyword);

    List<BillingRecord> billingsForAccount(String accountId, Collection<String> contextOrgIds);

    void saveBilling(BillingRecord billing);

    boolean deliveryExists(String orderId);

    void saveDelivery(DeliveryRecord delivery);

    List<AuditRecord> audits(String keyword);

    void saveAudit(AuditRecord audit);

    List<RetryTask> retryTasks();

    void saveRetryTask(RetryTask task);
}
