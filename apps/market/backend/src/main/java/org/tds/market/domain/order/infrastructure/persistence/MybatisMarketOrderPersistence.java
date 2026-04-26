package org.tds.market.domain.order.infrastructure.persistence;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Repository;
import org.springframework.util.StringUtils;
import org.tds.market.domain.order.infrastructure.persistence.entity.MarketDeliveryRecordEntity;
import org.tds.market.domain.order.infrastructure.persistence.entity.MarketOrderEntity;
import org.tds.market.domain.order.infrastructure.persistence.entity.MarketOutboxEventEntity;
import org.tds.market.domain.order.infrastructure.persistence.mapper.MarketDeliveryRecordMapper;
import org.tds.market.domain.order.infrastructure.persistence.mapper.MarketOrderMapper;
import org.tds.market.domain.order.infrastructure.persistence.mapper.MarketOutboxEventMapper;
import org.tds.market.domain.model.MarketModels.MarketOrder;
import org.tds.market.domain.model.MarketModels.OutboxEvent;

@Repository
@Profile("mysql")
public class MybatisMarketOrderPersistence implements MarketOrderPersistence {
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();
    private final MarketOrderMapper orderMapper;
    private final MarketOutboxEventMapper outboxMapper;
    private final MarketDeliveryRecordMapper deliveryMapper;

    public MybatisMarketOrderPersistence(
            MarketOrderMapper orderMapper,
            MarketOutboxEventMapper outboxMapper,
            MarketDeliveryRecordMapper deliveryMapper) {
        this.orderMapper = orderMapper;
        this.outboxMapper = outboxMapper;
        this.deliveryMapper = deliveryMapper;
    }

    @Override
    public MarketOrder orderById(String orderId) {
        var entity = orderMapper.selectById(orderId);
        return entity == null ? null : toOrder(entity);
    }

    @Override
    public List<MarketOrder> orders(String keyword) {
        return orderMapper.selectList(new LambdaQueryWrapper<MarketOrderEntity>()
                        .orderByDesc(MarketOrderEntity::getUpdatedAt))
                .stream()
                .map(this::toOrder)
                .filter(item -> matches(keyword, item.orderId(), item.assetTitle(), item.consumerOrgName(), item.applicantName()))
                .toList();
    }

    @Override
    public List<MarketOrder> ordersForAccount(String accountId, Collection<String> contextOrgIds, String keyword) {
        return orders(keyword).stream()
                .filter(item -> item.applicantAccountId().equals(accountId) || contextOrgIds.contains(item.consumerOrgId()))
                .toList();
    }

    @Override
    public List<MarketOrder> deliveredOrdersForAccount(String accountId, Collection<String> contextOrgIds) {
        var deliveries = deliveryMapper.selectList(new QueryWrapper<MarketDeliveryRecordEntity>()
                .orderByDesc("created_at"));
        var orderIds = deliveries.stream()
                .map(item -> item.orderId)
                .distinct()
                .toList();
        if (orderIds.isEmpty()) {
            return List.of();
        }
        var ordersById = orderMapper.selectBatchIds(orderIds).stream()
                .map(this::toOrder)
                .collect(LinkedHashMap<String, MarketOrder>::new,
                        (items, item) -> items.put(item.orderId(), item),
                        LinkedHashMap::putAll);
        var delivered = new LinkedHashMap<String, MarketOrder>();
        for (var delivery : deliveries) {
            var order = ordersById.get(delivery.orderId);
            if (order != null
                    && (order.applicantAccountId().equals(accountId) || contextOrgIds.contains(order.consumerOrgId()))) {
                delivered.putIfAbsent(order.orderId(), order);
            }
        }
        return List.copyOf(delivered.values());
    }

    @Override
    public void saveOrder(MarketOrder order) {
        var entity = toOrderEntity(order);
        if (orderMapper.updateById(entity) == 0) {
            orderMapper.insert(entity);
        }
    }

    @Override
    public List<OutboxEvent> outboxEvents() {
        return outboxMapper.selectList(new LambdaQueryWrapper<MarketOutboxEventEntity>()
                        .orderByDesc(MarketOutboxEventEntity::getCreatedAt))
                .stream()
                .map(this::toOutbox)
                .toList();
    }

    @Override
    public boolean outboxExists(String commandKey) {
        return outboxByCommandKey(commandKey) != null;
    }

    @Override
    public OutboxEvent outboxByCommandKey(String commandKey) {
        var records = outboxMapper.selectList(new LambdaQueryWrapper<MarketOutboxEventEntity>()
                .eq(MarketOutboxEventEntity::getCommandKey, commandKey)
                .last("LIMIT 1"));
        return records.isEmpty() ? null : toOutbox(records.getFirst());
    }

    @Override
    public void saveOutbox(OutboxEvent event) {
        var entity = toOutboxEntity(event);
        if (outboxMapper.updateById(entity) == 0) {
            outboxMapper.insert(entity);
        }
    }

    private MarketOrder toOrder(MarketOrderEntity entity) {
        return new MarketOrder(
                entity.getOrderId(),
                entity.getListingId(),
                entity.getAssetTitle(),
                entity.getProviderOrgId(),
                entity.getProviderConnectorId(),
                entity.getConsumerSubjectType(),
                entity.getConsumerOrgId(),
                entity.getConsumerOrgName(),
                entity.getConsumerConnectorId(),
                entity.getApplicantAccountId(),
                entity.getApplicantName(),
                entity.getUsagePurpose(),
                entity.getDeliveryMode(),
                entity.getApprovalStatus(),
                entity.getTrustStatus(),
                entity.getExchangeStatus(),
                entity.getBillingStatus(),
                entity.getStsGrantId(),
                entity.getCreatedAt(),
                entity.getUpdatedAt());
    }

    private MarketOrderEntity toOrderEntity(MarketOrder order) {
        var entity = new MarketOrderEntity();
        entity.setOrderId(order.orderId());
        entity.setListingId(order.listingId());
        entity.setAssetTitle(order.assetTitle());
        entity.setProviderOrgId(order.providerOrgId());
        entity.setProviderConnectorId(order.providerConnectorId());
        entity.setConsumerSubjectType(order.consumerSubjectType());
        entity.setConsumerOrgId(order.consumerOrgId());
        entity.setConsumerOrgName(order.consumerOrgName());
        entity.setConsumerConnectorId(order.consumerConnectorId());
        entity.setApplicantAccountId(order.applicantAccountId());
        entity.setApplicantName(order.applicantName());
        entity.setUsagePurpose(order.usagePurpose());
        entity.setDeliveryMode(order.deliveryMode());
        entity.setApprovalStatus(order.approvalStatus());
        entity.setTrustStatus(order.trustStatus());
        entity.setExchangeStatus(order.exchangeStatus());
        entity.setBillingStatus(order.billingStatus());
        entity.setStsGrantId(order.stsGrantId());
        entity.setOrderRequestId("order-request:" + order.orderId());
        entity.setCreatedAt(order.createdAt());
        entity.setUpdatedAt(order.updatedAt());
        return entity;
    }

    private OutboxEvent toOutbox(MarketOutboxEventEntity entity) {
        return new OutboxEvent(
                entity.getEventId(),
                entity.getEventType(),
                entity.getAggregateType(),
                entity.getAggregateId(),
                entity.getCommandKey(),
                jsonMap(entity.getPayloadJson()),
                entity.getStatus(),
                entity.getRetryCount() == null ? 0 : entity.getRetryCount(),
                entity.getNextRetryAt(),
                entity.getErrorMessage(),
                entity.getCreatedAt(),
                entity.getUpdatedAt());
    }

    private MarketOutboxEventEntity toOutboxEntity(OutboxEvent event) {
        var entity = new MarketOutboxEventEntity();
        entity.setEventId(event.eventId());
        entity.setEventType(event.eventType());
        entity.setAggregateType(event.aggregateType());
        entity.setAggregateId(event.aggregateId());
        entity.setCommandKey(event.commandKey());
        entity.setPayloadJson(jsonObject(event.payload()));
        entity.setStatus(event.status());
        entity.setRetryCount(event.retryCount());
        entity.setNextRetryAt(event.nextRetryAt());
        entity.setErrorMessage(event.errorMessage());
        entity.setCreatedAt(event.createdAt());
        entity.setUpdatedAt(event.updatedAt());
        return entity;
    }

    private Map<String, Object> jsonMap(String json) {
        if (!StringUtils.hasText(json)) {
            return new LinkedHashMap<>();
        }
        try {
            return OBJECT_MAPPER.readValue(json, new TypeReference<>() {
            });
        } catch (Exception ex) {
            return new LinkedHashMap<>();
        }
    }

    private String jsonObject(Map<String, Object> payload) {
        try {
            return OBJECT_MAPPER.writeValueAsString(payload == null ? Map.of() : payload);
        } catch (Exception ex) {
            return "{}";
        }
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
}
