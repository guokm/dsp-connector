package org.tds.market.domain.order.infrastructure.persistence;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import java.util.Collection;
import java.util.List;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Repository;
import org.springframework.util.StringUtils;
import org.tds.market.domain.order.infrastructure.persistence.entity.MarketAuditRecordEntity;
import org.tds.market.domain.order.infrastructure.persistence.entity.MarketBillingRecordEntity;
import org.tds.market.domain.order.infrastructure.persistence.entity.MarketDeliveryRecordEntity;
import org.tds.market.domain.order.infrastructure.persistence.entity.MarketExchangeExecutionEntity;
import org.tds.market.domain.order.infrastructure.persistence.entity.MarketIdempotencyRecordEntity;
import org.tds.market.domain.order.infrastructure.persistence.entity.MarketRetryTaskEntity;
import org.tds.market.domain.order.infrastructure.persistence.entity.MarketStsGrantEntity;
import org.tds.market.domain.order.infrastructure.persistence.mapper.MarketAuditRecordMapper;
import org.tds.market.domain.order.infrastructure.persistence.mapper.MarketBillingRecordMapper;
import org.tds.market.domain.order.infrastructure.persistence.mapper.MarketDeliveryRecordMapper;
import org.tds.market.domain.order.infrastructure.persistence.mapper.MarketExchangeExecutionMapper;
import org.tds.market.domain.order.infrastructure.persistence.mapper.MarketIdempotencyRecordMapper;
import org.tds.market.domain.order.infrastructure.persistence.mapper.MarketRetryTaskMapper;
import org.tds.market.domain.order.infrastructure.persistence.mapper.MarketStsGrantMapper;
import org.tds.market.domain.model.MarketModels.AuditRecord;
import org.tds.market.domain.model.MarketModels.BillingRecord;
import org.tds.market.domain.model.MarketModels.DeliveryRecord;
import org.tds.market.domain.model.MarketModels.ExchangeExecution;
import org.tds.market.domain.model.MarketModels.IdempotencyRecord;
import org.tds.market.domain.model.MarketModels.RetryTask;
import org.tds.market.domain.model.MarketModels.StsGrantSnapshot;

@Repository
@Profile("mysql")
public class MybatisMarketFlowPersistence implements MarketFlowPersistence {
    private final MarketIdempotencyRecordMapper idempotencyMapper;
    private final MarketStsGrantMapper stsGrantMapper;
    private final MarketExchangeExecutionMapper exchangeMapper;
    private final MarketBillingRecordMapper billingMapper;
    private final MarketDeliveryRecordMapper deliveryMapper;
    private final MarketAuditRecordMapper auditMapper;
    private final MarketRetryTaskMapper retryTaskMapper;

    public MybatisMarketFlowPersistence(
            MarketIdempotencyRecordMapper idempotencyMapper,
            MarketStsGrantMapper stsGrantMapper,
            MarketExchangeExecutionMapper exchangeMapper,
            MarketBillingRecordMapper billingMapper,
            MarketDeliveryRecordMapper deliveryMapper,
            MarketAuditRecordMapper auditMapper,
            MarketRetryTaskMapper retryTaskMapper) {
        this.idempotencyMapper = idempotencyMapper;
        this.stsGrantMapper = stsGrantMapper;
        this.exchangeMapper = exchangeMapper;
        this.billingMapper = billingMapper;
        this.deliveryMapper = deliveryMapper;
        this.auditMapper = auditMapper;
        this.retryTaskMapper = retryTaskMapper;
    }

    @Override
    public IdempotencyRecord idempotencyByKey(String key) {
        var entity = idempotencyMapper.selectById(key);
        return entity == null ? null : toIdempotency(entity);
    }

    @Override
    public void saveIdempotency(IdempotencyRecord record) {
        var entity = toIdempotencyEntity(record);
        if (idempotencyMapper.updateById(entity) == 0) {
            idempotencyMapper.insert(entity);
        }
    }

    @Override
    public StsGrantSnapshot stsGrantById(String grantId) {
        var entity = stsGrantMapper.selectById(grantId);
        return entity == null ? null : toStsGrant(entity);
    }

    @Override
    public StsGrantSnapshot activeGrantByOrderId(String orderId) {
        var records = stsGrantMapper.selectList(new QueryWrapper<MarketStsGrantEntity>()
                .eq("order_id", orderId)
                .eq("status", "ACTIVE")
                .orderByDesc("issued_at")
                .last("LIMIT 1"));
        return records.isEmpty() ? null : toStsGrant(records.getFirst());
    }

    @Override
    public List<StsGrantSnapshot> stsGrants() {
        return stsGrantMapper.selectList(new QueryWrapper<MarketStsGrantEntity>().orderByDesc("issued_at"))
                .stream()
                .map(this::toStsGrant)
                .toList();
    }

    @Override
    public List<StsGrantSnapshot> stsGrantsForAccount(String accountId, Collection<String> contextOrgIds) {
        return stsGrants().stream()
                .filter(item -> item.subjectAccountId().equals(accountId) || contextOrgIds.contains(item.subjectOrgId()))
                .toList();
    }

    @Override
    public void saveStsGrant(StsGrantSnapshot grant) {
        var entity = toStsGrantEntity(grant);
        if (stsGrantMapper.updateById(entity) == 0) {
            stsGrantMapper.insert(entity);
        }
    }

    @Override
    public ExchangeExecution exchangeByOrderId(String orderId) {
        var records = exchangeMapper.selectList(new QueryWrapper<MarketExchangeExecutionEntity>()
                .eq("order_id", orderId)
                .last("LIMIT 1"));
        return records.isEmpty() ? null : toExchange(records.getFirst());
    }

    @Override
    public void saveExchange(ExchangeExecution execution) {
        var entity = toExchangeEntity(execution);
        if (exchangeMapper.updateById(entity) == 0) {
            exchangeMapper.insert(entity);
        }
    }

    @Override
    public boolean billingExists(String orderId) {
        return billingMapper.selectCount(new QueryWrapper<MarketBillingRecordEntity>().eq("order_id", orderId)) > 0;
    }

    @Override
    public List<BillingRecord> billings(String keyword) {
        return billingMapper.selectList(new QueryWrapper<MarketBillingRecordEntity>().orderByDesc("created_at"))
                .stream()
                .map(this::toBilling)
                .filter(item -> matches(keyword, item.billingId(), item.orderId(), item.payerOrgId(), item.payeeOrgId()))
                .toList();
    }

    @Override
    public List<BillingRecord> billingsForAccount(String accountId, Collection<String> contextOrgIds) {
        return billings("").stream()
                .filter(item -> item.payerAccountId().equals(accountId) || contextOrgIds.contains(item.payerOrgId()))
                .toList();
    }

    @Override
    public void saveBilling(BillingRecord billing) {
        var entity = toBillingEntity(billing);
        if (billingMapper.updateById(entity) == 0) {
            billingMapper.insert(entity);
        }
    }

    @Override
    public boolean deliveryExists(String orderId) {
        return deliveryMapper.selectCount(new QueryWrapper<MarketDeliveryRecordEntity>().eq("order_id", orderId)) > 0;
    }

    @Override
    public void saveDelivery(DeliveryRecord delivery) {
        var entity = toDeliveryEntity(delivery);
        if (deliveryMapper.updateById(entity) == 0) {
            deliveryMapper.insert(entity);
        }
    }

    @Override
    public List<AuditRecord> audits(String keyword) {
        return auditMapper.selectList(new QueryWrapper<MarketAuditRecordEntity>().orderByDesc("created_at"))
                .stream()
                .map(this::toAudit)
                .filter(item -> matches(keyword, item.operationType(), item.businessType(), item.businessId(), item.detail()))
                .toList();
    }

    @Override
    public void saveAudit(AuditRecord audit) {
        var entity = toAuditEntity(audit);
        if (auditMapper.updateById(entity) == 0) {
            auditMapper.insert(entity);
        }
    }

    @Override
    public List<RetryTask> retryTasks() {
        return retryTaskMapper.selectList(new QueryWrapper<MarketRetryTaskEntity>().orderByDesc("created_at"))
                .stream()
                .map(this::toRetryTask)
                .toList();
    }

    @Override
    public void saveRetryTask(RetryTask task) {
        var entity = toRetryTaskEntity(task);
        if (retryTaskMapper.updateById(entity) == 0) {
            retryTaskMapper.insert(entity);
        }
    }

    private IdempotencyRecord toIdempotency(MarketIdempotencyRecordEntity entity) {
        return new IdempotencyRecord(entity.idempotencyKey, entity.businessType, entity.businessId,
                entity.payloadHash, entity.status, entity.createdAt, entity.updatedAt);
    }

    private MarketIdempotencyRecordEntity toIdempotencyEntity(IdempotencyRecord record) {
        var entity = new MarketIdempotencyRecordEntity();
        entity.idempotencyKey = record.idempotencyKey();
        entity.businessType = record.businessType();
        entity.businessId = record.businessId();
        entity.payloadHash = record.payloadHash();
        entity.resultJson = "{\"status\":\"" + record.status() + "\"}";
        entity.status = record.status();
        entity.createdAt = record.createdAt();
        entity.updatedAt = record.updatedAt();
        return entity;
    }

    private StsGrantSnapshot toStsGrant(MarketStsGrantEntity entity) {
        return new StsGrantSnapshot(entity.grantId, entity.subjectAccountId, entity.subjectOrgId,
                entity.connectorId, entity.assetId, entity.listingId, entity.orderId, entity.audience,
                entity.scope, entity.tokenFingerprint, entity.status, entity.issuedAt, entity.expiresAt);
    }

    private MarketStsGrantEntity toStsGrantEntity(StsGrantSnapshot grant) {
        var entity = new MarketStsGrantEntity();
        entity.grantId = grant.grantId();
        entity.subjectAccountId = grant.subjectAccountId();
        entity.subjectOrgId = grant.subjectOrgId();
        entity.connectorId = grant.connectorId();
        entity.assetId = grant.assetId();
        entity.listingId = grant.listingId();
        entity.orderId = grant.orderId();
        entity.audience = grant.audience();
        entity.scope = grant.scope();
        entity.tokenFingerprint = grant.tokenFingerprint();
        entity.commandKey = "sts:" + firstText(grant.orderId(), grant.grantId());
        entity.status = grant.status();
        entity.issuedAt = grant.issuedAt();
        entity.expiresAt = grant.expiresAt();
        return entity;
    }

    private ExchangeExecution toExchange(MarketExchangeExecutionEntity entity) {
        return new ExchangeExecution(entity.executionId, entity.orderId, entity.negotiationId,
                entity.contractAgreementId, entity.transferId, entity.providerConnectorId,
                entity.consumerConnectorId, entity.exchangeStatus, entity.errorMessage,
                entity.startedAt, entity.completedAt);
    }

    private MarketExchangeExecutionEntity toExchangeEntity(ExchangeExecution execution) {
        var entity = new MarketExchangeExecutionEntity();
        entity.executionId = execution.executionId();
        entity.orderId = execution.orderId();
        entity.commandKey = "exchange:" + execution.orderId();
        entity.negotiationId = execution.negotiationId();
        entity.contractAgreementId = execution.contractAgreementId();
        entity.transferId = execution.transferId();
        entity.providerConnectorId = execution.providerConnectorId();
        entity.consumerConnectorId = execution.consumerConnectorId();
        entity.exchangeStatus = execution.exchangeStatus();
        entity.errorMessage = execution.errorMessage();
        entity.startedAt = execution.startedAt();
        entity.completedAt = execution.completedAt();
        return entity;
    }

    private BillingRecord toBilling(MarketBillingRecordEntity entity) {
        return new BillingRecord(entity.billingId, entity.orderId, entity.payerSubjectType,
                entity.payerOrgId, entity.payerAccountId, entity.payeeOrgId, entity.amount,
                entity.currency, entity.billingStatus, entity.walletSettlementId, entity.createdAt);
    }

    private MarketBillingRecordEntity toBillingEntity(BillingRecord billing) {
        var entity = new MarketBillingRecordEntity();
        entity.billingId = billing.billingId();
        entity.ledgerNo = "LEDGER-" + billing.billingId();
        entity.orderId = billing.orderId();
        entity.payerSubjectType = billing.payerSubjectType();
        entity.payerOrgId = billing.payerOrgId();
        entity.payerAccountId = billing.payerAccountId();
        entity.payeeOrgId = billing.payeeOrgId();
        entity.amount = billing.amount();
        entity.currency = billing.currency();
        entity.billingStatus = billing.billingStatus();
        entity.walletSettlementId = billing.walletSettlementId();
        entity.commandKey = "billing:" + billing.orderId();
        entity.createdAt = billing.createdAt();
        return entity;
    }

    private MarketDeliveryRecordEntity toDeliveryEntity(DeliveryRecord delivery) {
        var entity = new MarketDeliveryRecordEntity();
        entity.deliveryId = delivery.deliveryId();
        entity.deliveryNo = delivery.deliveryNo();
        entity.orderId = delivery.orderId();
        entity.listingId = delivery.listingId();
        entity.deliveryMode = delivery.deliveryMode();
        entity.deliveryStatus = delivery.deliveryStatus();
        entity.workspaceUrl = delivery.workspaceUrl();
        entity.commandKey = delivery.commandKey();
        entity.createdAt = delivery.createdAt();
        return entity;
    }

    private AuditRecord toAudit(MarketAuditRecordEntity entity) {
        return new AuditRecord(entity.auditId, entity.requestId, entity.accountId, entity.orgId,
                entity.operationType, entity.businessType, entity.businessId, entity.result,
                entity.detail, entity.createdAt);
    }

    private MarketAuditRecordEntity toAuditEntity(AuditRecord audit) {
        var entity = new MarketAuditRecordEntity();
        entity.auditId = audit.auditId();
        entity.requestId = audit.requestId();
        entity.accountId = audit.accountId();
        entity.orgId = audit.orgId();
        entity.operationType = audit.operationType();
        entity.businessType = audit.businessType();
        entity.businessId = audit.businessId();
        entity.result = audit.result();
        entity.detail = audit.detail();
        entity.createdAt = audit.createdAt();
        return entity;
    }

    private RetryTask toRetryTask(MarketRetryTaskEntity entity) {
        return new RetryTask(entity.retryTaskId, entity.eventId, entity.commandKey, entity.taskType,
                entity.retryStatus, entity.retryCount == null ? 0 : entity.retryCount,
                entity.errorMessage, entity.createdAt, entity.nextRetryAt);
    }

    private MarketRetryTaskEntity toRetryTaskEntity(RetryTask task) {
        var entity = new MarketRetryTaskEntity();
        entity.retryTaskId = task.retryTaskId();
        entity.eventId = task.eventId();
        entity.commandKey = task.commandKey();
        entity.taskType = task.taskType();
        entity.retryStatus = task.retryStatus();
        entity.retryCount = task.retryCount();
        entity.errorMessage = task.errorMessage();
        entity.createdAt = task.createdAt();
        entity.nextRetryAt = task.nextRetryAt();
        return entity;
    }

    private boolean matches(String keyword, String... values) {
        if (!StringUtils.hasText(keyword)) {
            return true;
        }
        var lowerKeyword = keyword.toLowerCase();
        for (var value : values) {
            if (value != null && value.toLowerCase().contains(lowerKeyword)) {
                return true;
            }
        }
        return false;
    }

    private String firstText(String value, String fallback) {
        return StringUtils.hasText(value) ? value : fallback;
    }
}
