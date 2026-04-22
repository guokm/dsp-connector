package org.tds.enterprise.domain.subscription.infrastructure.persistence.repository;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Repository;
import org.springframework.util.StringUtils;
import org.tds.enterprise.domain.portal.infrastructure.persistence.entity.DataApplicationOrderEntity;
import org.tds.enterprise.domain.portal.infrastructure.persistence.mapper.DataApplicationOrderMapper;
import org.tds.enterprise.domain.subscription.contract.dto.SubscriptionEndpointSaveDTO;
import org.tds.enterprise.domain.subscription.contract.dto.SubscriptionTaskSaveDTO;
import org.tds.enterprise.domain.subscription.contract.vo.SubscriptionCallbackLogVO;
import org.tds.enterprise.domain.subscription.contract.vo.SubscriptionEndpointVO;
import org.tds.enterprise.domain.subscription.contract.vo.SubscriptionTaskVO;
import org.tds.enterprise.domain.subscription.contract.vo.UsageRecordVO;
import org.tds.enterprise.domain.subscription.infrastructure.persistence.entity.SubscriptionCallbackLogEntity;
import org.tds.enterprise.domain.subscription.infrastructure.persistence.entity.SubscriptionDeliveryRecordEntity;
import org.tds.enterprise.domain.subscription.infrastructure.persistence.entity.SubscriptionEndpointEntity;
import org.tds.enterprise.domain.subscription.infrastructure.persistence.entity.SubscriptionTaskEntity;
import org.tds.enterprise.domain.subscription.infrastructure.persistence.mapper.SubscriptionCallbackLogMapper;
import org.tds.enterprise.domain.subscription.infrastructure.persistence.mapper.SubscriptionDeliveryRecordMapper;
import org.tds.enterprise.domain.subscription.infrastructure.persistence.mapper.SubscriptionEndpointMapper;
import org.tds.enterprise.domain.subscription.infrastructure.persistence.mapper.SubscriptionTaskMapper;
import org.tds.enterprise.foundation.api.PageResult;
import org.tds.enterprise.foundation.contract.dto.PageQueryDTO;
import org.tds.enterprise.foundation.exception.BusinessException;
import org.tds.enterprise.foundation.tenant.DataScopeSupport;
import org.tds.enterprise.foundation.tenant.TenantContext;

/**
 * 订阅域仓储。
 */
@Repository
public class SubscriptionRepository {
    private static final DateTimeFormatter DISPLAY_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final SubscriptionTaskMapper subscriptionTaskMapper;
    private final SubscriptionDeliveryRecordMapper subscriptionDeliveryRecordMapper;
    private final SubscriptionCallbackLogMapper subscriptionCallbackLogMapper;
    private final SubscriptionEndpointMapper subscriptionEndpointMapper;
    private final DataApplicationOrderMapper dataApplicationOrderMapper;

    public SubscriptionRepository(
            SubscriptionTaskMapper subscriptionTaskMapper,
            SubscriptionDeliveryRecordMapper subscriptionDeliveryRecordMapper,
            SubscriptionCallbackLogMapper subscriptionCallbackLogMapper,
            SubscriptionEndpointMapper subscriptionEndpointMapper,
            DataApplicationOrderMapper dataApplicationOrderMapper) {
        this.subscriptionTaskMapper = subscriptionTaskMapper;
        this.subscriptionDeliveryRecordMapper = subscriptionDeliveryRecordMapper;
        this.subscriptionCallbackLogMapper = subscriptionCallbackLogMapper;
        this.subscriptionEndpointMapper = subscriptionEndpointMapper;
        this.dataApplicationOrderMapper = dataApplicationOrderMapper;
    }

    public PageResult<SubscriptionTaskVO> pageTasks(PageQueryDTO queryDTO, TenantContext context) {
        var pageNo = normalizePageNo(queryDTO);
        var pageSize = normalizePageSize(queryDTO);
        var page = new Page<SubscriptionTaskEntity>(pageNo, pageSize);
        var result = subscriptionTaskMapper.selectPage(page, Wrappers.<SubscriptionTaskEntity>lambdaQuery()
                .eq(DataScopeSupport.shouldFilterByTenant(context), SubscriptionTaskEntity::getTenantId, context.tenantId())
                .eq(DataScopeSupport.shouldFilterBySelf(context), SubscriptionTaskEntity::getCreator, context.displayName())
                .like(queryDTO != null && StringUtils.hasText(queryDTO.keyword()), SubscriptionTaskEntity::getAssetName, queryDTO.keyword())
                .eq(queryDTO != null && StringUtils.hasText(queryDTO.status()), SubscriptionTaskEntity::getStatus, queryDTO.status())
                .orderByDesc(SubscriptionTaskEntity::getUpdatedAt));
        return PageResult.of(result.getRecords().stream().map(this::toTaskVO).toList(), result.getTotal(), pageNo, pageSize);
    }

    public SubscriptionTaskVO saveTask(SubscriptionTaskSaveDTO command, String creator, TenantContext context) {
        ensureEndpointAccessible(command.endpointId(), context);
        var entity = new SubscriptionTaskEntity();
        entity.setSubscriptionTaskId(command.subscriptionTaskId() == null || command.subscriptionTaskId().isBlank()
                ? "sub-" + UUID.randomUUID().toString().substring(0, 8)
                : command.subscriptionTaskId());
        entity.setTenantId(context.tenantId());
        entity.setApplicationOrderNo(command.applicationOrderNo());
        entity.setAssetName(command.assetName());
        entity.setEndpointId(command.endpointId());
        entity.setScheduleExpression(command.scheduleExpression());
        entity.setStatus("RUNNING");
        entity.setCreator(creator);
        subscriptionTaskMapper.insert(entity);
        return toTaskVO(entity);
    }

    public SubscriptionTaskEntity createTaskForApprovedApplication(DataApplicationOrderEntity order, String creator) {
        var existingTask = subscriptionTaskMapper.selectOne(Wrappers.<SubscriptionTaskEntity>lambdaQuery()
                .eq(SubscriptionTaskEntity::getApplicationOrderNo, order.getApplicationOrderNo())
                .orderByDesc(SubscriptionTaskEntity::getCreatedAt)
                .last("limit 1"));
        if (existingTask != null) {
            return existingTask;
        }
        var endpoint = resolveEndpointForApprovedApplication(order);
        var now = LocalDateTime.now();
        var entity = new SubscriptionTaskEntity();
        entity.setSubscriptionTaskId("sub-" + UUID.randomUUID().toString().substring(0, 8));
        entity.setTenantId(order.getTenantId());
        entity.setApplicationOrderNo(order.getApplicationOrderNo());
        entity.setAssetName(order.getAssetName());
        entity.setEndpointId(endpoint.getEndpointId());
        entity.setScheduleExpression(StringUtils.hasText(order.getSubscriptionScheduleExpression())
                ? order.getSubscriptionScheduleExpression()
                : "0 0 * * *");
        entity.setStatus("RUNNING");
        entity.setCreator(StringUtils.hasText(creator) ? creator : order.getApplicant());
        entity.setCreatedAt(now);
        entity.setUpdatedAt(now);
        subscriptionTaskMapper.insert(entity);
        return entity;
    }

    public SubscriptionTaskEntity findTaskEntity(String subscriptionTaskId) {
        return subscriptionTaskMapper.selectOne(Wrappers.<SubscriptionTaskEntity>lambdaQuery()
                .eq(SubscriptionTaskEntity::getSubscriptionTaskId, subscriptionTaskId)
                .last("limit 1"));
    }

    public SubscriptionTaskEntity findTaskEntity(String subscriptionTaskId, TenantContext context) {
        return subscriptionTaskMapper.selectOne(Wrappers.<SubscriptionTaskEntity>lambdaQuery()
                .eq(SubscriptionTaskEntity::getSubscriptionTaskId, subscriptionTaskId)
                .eq(DataScopeSupport.shouldFilterByTenant(context), SubscriptionTaskEntity::getTenantId, context.tenantId())
                .eq(DataScopeSupport.shouldFilterBySelf(context), SubscriptionTaskEntity::getCreator, context.displayName())
                .last("limit 1"));
    }

    public SubscriptionTaskVO updateStatus(String subscriptionTaskId, String status, TenantContext context) {
        var entity = requireTask(subscriptionTaskId, context);
        entity.setStatus(status);
        entity.setUpdatedAt(LocalDateTime.now());
        subscriptionTaskMapper.updateById(entity);
        return toTaskVO(entity);
    }

    public void touchTaskExecution(String subscriptionTaskId) {
        var task = findTaskEntity(subscriptionTaskId);
        if (task == null) {
            return;
        }
        task.setLastExecutionAt(LocalDateTime.now());
        task.setUpdatedAt(LocalDateTime.now());
        subscriptionTaskMapper.updateById(task);
    }

    public void updateTaskSettlementResult(String subscriptionTaskId, String settlementId, String rewardStatus) {
        var task = findTaskEntity(subscriptionTaskId);
        if (task == null) {
            return;
        }
        task.setSettlementId(settlementId);
        task.setRewardStatus(rewardStatus);
        task.setUpdatedAt(LocalDateTime.now());
        subscriptionTaskMapper.updateById(task);
    }

    public SubscriptionDeliveryRecordEntity saveDeliveryRecord(
            String subscriptionTaskId,
            String tenantId,
            String endpointId,
            String deliveryStatus,
            String payloadSummary) {
        var delivery = new SubscriptionDeliveryRecordEntity();
        delivery.setDeliveryId("delivery-" + UUID.randomUUID().toString().substring(0, 8));
        delivery.setSubscriptionTaskId(subscriptionTaskId);
        delivery.setTenantId(tenantId);
        delivery.setEndpointId(endpointId);
        delivery.setDeliveryStatus(deliveryStatus);
        delivery.setPayloadSummary(payloadSummary);
        delivery.setDeliveredAt(LocalDateTime.now());
        subscriptionDeliveryRecordMapper.insert(delivery);
        return delivery;
    }

    public SubscriptionCallbackLogVO saveCallbackLog(
            String subscriptionTaskId,
            String tenantId,
            String endpointId,
            String callbackUrl,
            String callbackStatus,
            int retryCount,
            String responseSummary,
            String eventId,
            String idempotencyKey,
            String signatureAlgorithm,
            String signatureValue,
            String requestHeadersSummary,
            LocalDateTime nextRetryAt) {
        var callback = new SubscriptionCallbackLogEntity();
        callback.setCallbackLogId("callback-" + UUID.randomUUID().toString().substring(0, 8));
        callback.setSubscriptionTaskId(subscriptionTaskId);
        callback.setTenantId(tenantId);
        callback.setEndpointId(endpointId);
        callback.setCallbackUrl(callbackUrl);
        callback.setCallbackStatus(callbackStatus);
        callback.setRetryCount(retryCount);
        callback.setResponseSummary(responseSummary);
        callback.setEventId(eventId);
        callback.setIdempotencyKey(idempotencyKey);
        callback.setSignatureAlgorithm(signatureAlgorithm);
        callback.setSignatureValue(signatureValue);
        callback.setRequestHeadersSummary(requestHeadersSummary);
        callback.setCreatedAt(LocalDateTime.now());
        callback.setUpdatedAt(LocalDateTime.now());
        callback.setNextRetryAt(nextRetryAt);
        subscriptionCallbackLogMapper.insert(callback);
        return toCallbackVO(callback);
    }

    public PageResult<SubscriptionEndpointVO> pageEndpoints(PageQueryDTO queryDTO, TenantContext context) {
        var pageNo = normalizePageNo(queryDTO);
        var pageSize = normalizePageSize(queryDTO);
        var page = new Page<SubscriptionEndpointEntity>(pageNo, pageSize);
        var result = subscriptionEndpointMapper.selectPage(page, Wrappers.<SubscriptionEndpointEntity>lambdaQuery()
                .eq(DataScopeSupport.shouldFilterByTenant(context), SubscriptionEndpointEntity::getTenantId, context.tenantId())
                .eq(DataScopeSupport.shouldFilterBySelf(context), SubscriptionEndpointEntity::getCreator, context.displayName())
                .like(queryDTO != null && StringUtils.hasText(queryDTO.keyword()), SubscriptionEndpointEntity::getEndpointName, queryDTO.keyword())
                .eq(queryDTO != null && StringUtils.hasText(queryDTO.status()), SubscriptionEndpointEntity::getStatus, queryDTO.status())
                .orderByDesc(SubscriptionEndpointEntity::getUpdatedAt));
        return PageResult.of(result.getRecords().stream().map(this::toEndpointVO).toList(), result.getTotal(), pageNo, pageSize);
    }

    public SubscriptionEndpointVO saveEndpoint(SubscriptionEndpointSaveDTO command, String creator, TenantContext context) {
        var entity = new SubscriptionEndpointEntity();
        entity.setEndpointId(command.endpointId() == null || command.endpointId().isBlank()
                ? "endpoint-" + UUID.randomUUID().toString().substring(0, 8)
                : command.endpointId());
        entity.setTenantId(context.tenantId());
        entity.setEndpointName(command.endpointName());
        entity.setCallbackUrl(command.callbackUrl());
        entity.setSecretKey(command.secretKey());
        entity.setStatus(StringUtils.hasText(command.status()) ? command.status() : "ENABLED");
        entity.setCreator(creator);
        entity.setCreatedAt(LocalDateTime.now());
        entity.setUpdatedAt(LocalDateTime.now());
        subscriptionEndpointMapper.insert(entity);
        return toEndpointVO(entity);
    }

    public SubscriptionEndpointVO updateEndpoint(SubscriptionEndpointSaveDTO command, TenantContext context) {
        var entity = requireEndpoint(command.endpointId(), context);
        entity.setEndpointName(command.endpointName());
        entity.setCallbackUrl(command.callbackUrl());
        entity.setSecretKey(command.secretKey());
        entity.setStatus(StringUtils.hasText(command.status()) ? command.status() : entity.getStatus());
        entity.setUpdatedAt(LocalDateTime.now());
        subscriptionEndpointMapper.updateById(entity);
        return toEndpointVO(entity);
    }

    public void deleteEndpoint(String endpointId, TenantContext context) {
        var entity = requireEndpoint(endpointId, context);
        subscriptionEndpointMapper.deleteById(entity.getId());
    }

    public SubscriptionEndpointEntity findEndpointEntity(String endpointId) {
        return subscriptionEndpointMapper.selectOne(Wrappers.<SubscriptionEndpointEntity>lambdaQuery()
                .eq(SubscriptionEndpointEntity::getEndpointId, endpointId)
                .last("limit 1"));
    }

    public SubscriptionEndpointEntity findEndpointEntity(String endpointId, TenantContext context) {
        return subscriptionEndpointMapper.selectOne(Wrappers.<SubscriptionEndpointEntity>lambdaQuery()
                .eq(SubscriptionEndpointEntity::getEndpointId, endpointId)
                .eq(DataScopeSupport.shouldFilterByTenant(context), SubscriptionEndpointEntity::getTenantId, context.tenantId())
                .eq(DataScopeSupport.shouldFilterBySelf(context), SubscriptionEndpointEntity::getCreator, context.displayName())
                .last("limit 1"));
    }

    public PageResult<SubscriptionCallbackLogVO> pageCallbackLogs(PageQueryDTO queryDTO, TenantContext context) {
        var pageNo = normalizePageNo(queryDTO);
        var pageSize = normalizePageSize(queryDTO);
        var page = new Page<SubscriptionCallbackLogEntity>(pageNo, pageSize);
        var result = subscriptionCallbackLogMapper.selectPage(page, Wrappers.<SubscriptionCallbackLogEntity>lambdaQuery()
                .eq(DataScopeSupport.shouldFilterByTenant(context), SubscriptionCallbackLogEntity::getTenantId, context.tenantId())
                .orderByDesc(SubscriptionCallbackLogEntity::getCreatedAt));
        return PageResult.of(result.getRecords().stream().map(this::toCallbackVO).toList(), result.getTotal(), pageNo, pageSize);
    }

    public SubscriptionCallbackLogEntity findCallbackLogEntity(String callbackLogId) {
        return subscriptionCallbackLogMapper.selectOne(Wrappers.<SubscriptionCallbackLogEntity>lambdaQuery()
                .eq(SubscriptionCallbackLogEntity::getCallbackLogId, callbackLogId)
                .last("limit 1"));
    }

    public SubscriptionCallbackLogEntity findCallbackLogEntity(String callbackLogId, TenantContext context) {
        return subscriptionCallbackLogMapper.selectOne(Wrappers.<SubscriptionCallbackLogEntity>lambdaQuery()
                .eq(SubscriptionCallbackLogEntity::getCallbackLogId, callbackLogId)
                .eq(DataScopeSupport.shouldFilterByTenant(context), SubscriptionCallbackLogEntity::getTenantId, context.tenantId())
                .last("limit 1"));
    }

    public SubscriptionCallbackLogVO updateCallbackLogResult(
            String callbackLogId,
            String callbackStatus,
            String responseSummary,
            String eventId,
            String idempotencyKey,
            String signatureAlgorithm,
            String signatureValue,
            String requestHeadersSummary,
            LocalDateTime nextRetryAt,
            boolean increaseRetryCount) {
        var entity = findCallbackLogEntity(callbackLogId);
        if (entity == null) {
            throw new BusinessException("未找到待处理的回调日志");
        }
        entity.setCallbackStatus(callbackStatus);
        entity.setResponseSummary(responseSummary);
        entity.setEventId(eventId);
        entity.setIdempotencyKey(idempotencyKey);
        entity.setSignatureAlgorithm(signatureAlgorithm);
        entity.setSignatureValue(signatureValue);
        entity.setRequestHeadersSummary(requestHeadersSummary);
        entity.setUpdatedAt(LocalDateTime.now());
        entity.setLastRetryAt(LocalDateTime.now());
        entity.setNextRetryAt(nextRetryAt);
        if (increaseRetryCount) {
            entity.setRetryCount(entity.getRetryCount() == null ? 1 : entity.getRetryCount() + 1);
        }
        subscriptionCallbackLogMapper.updateById(entity);
        return toCallbackVO(entity);
    }

    public List<SubscriptionCallbackLogEntity> listDueCallbackLogs(int limit, int maxRetryCount) {
        return subscriptionCallbackLogMapper.selectList(Wrappers.<SubscriptionCallbackLogEntity>lambdaQuery()
                .eq(SubscriptionCallbackLogEntity::getCallbackStatus, "FAILED")
                .lt(SubscriptionCallbackLogEntity::getRetryCount, maxRetryCount)
                .le(SubscriptionCallbackLogEntity::getNextRetryAt, LocalDateTime.now())
                .orderByAsc(SubscriptionCallbackLogEntity::getNextRetryAt)
                .last("limit " + limit));
    }

    public List<SubscriptionTaskEntity> listRunnableTasks(int limit) {
        return subscriptionTaskMapper.selectList(Wrappers.<SubscriptionTaskEntity>lambdaQuery()
                .eq(SubscriptionTaskEntity::getStatus, "RUNNING")
                .orderByAsc(SubscriptionTaskEntity::getLastExecutionAt)
                .orderByAsc(SubscriptionTaskEntity::getCreatedAt)
                .last("limit " + limit));
    }

    public List<UsageRecordVO> listSubscriptionUsageRecords(TenantContext context) {
        return subscriptionDeliveryRecordMapper.selectList(Wrappers.<SubscriptionDeliveryRecordEntity>lambdaQuery()
                        .eq(shouldFilterByTenant(context), SubscriptionDeliveryRecordEntity::getTenantId, context.tenantId())
                        .orderByDesc(SubscriptionDeliveryRecordEntity::getDeliveredAt))
                .stream()
                .map(record -> {
                    var task = findTaskEntity(record.getSubscriptionTaskId());
                    var order = task == null ? null : dataApplicationOrderMapper.selectOne(Wrappers.<DataApplicationOrderEntity>lambdaQuery()
                            .eq(DataApplicationOrderEntity::getApplicationOrderNo, task.getApplicationOrderNo())
                            .last("limit 1"));
                    if (!canViewUsage(context, task, order)) {
                        return null;
                    }
                    return new UsageRecordVO(
                        record.getDeliveryId(),
                        "SUBSCRIPTION",
                        task == null ? record.getSubscriptionTaskId() : task.getApplicationOrderNo(),
                        task == null ? record.getSubscriptionTaskId() : task.getAssetName(),
                        record.getDeliveryStatus(),
                        record.getPayloadSummary(),
                        record.getDeliveredAt() == null ? "-" : record.getDeliveredAt().format(DISPLAY_TIME_FORMATTER));
                })
                .filter(java.util.Objects::nonNull)
                .toList();
    }

    private boolean canViewUsage(TenantContext context, SubscriptionTaskEntity task, DataApplicationOrderEntity order) {
        if (order != null) {
            if (DataScopeSupport.shouldFilterByTenant(context) && !context.tenantId().equals(order.getTenantId())) {
                return false;
            }
            if (DataScopeSupport.shouldFilterByOrg(context) && !context.orgId().equals(order.getOrgId())) {
                return false;
            }
            return !DataScopeSupport.shouldFilterBySelf(context) || context.displayName().equals(order.getApplicant());
        }
        if (task == null) {
            return !DataScopeSupport.shouldFilterBySelf(context);
        }
        if (DataScopeSupport.shouldFilterByTenant(context) && !context.tenantId().equals(task.getTenantId())) {
            return false;
        }
        return !DataScopeSupport.shouldFilterBySelf(context) || context.displayName().equals(task.getCreator());
    }

    private SubscriptionTaskEntity requireTask(String subscriptionTaskId, TenantContext context) {
        var entity = findTaskEntity(subscriptionTaskId, context);
        if (entity == null) {
            throw new BusinessException("未找到订阅任务");
        }
        return entity;
    }

    private SubscriptionEndpointEntity requireEndpoint(String endpointId, TenantContext context) {
        var entity = findEndpointEntity(endpointId, context);
        if (entity == null) {
            throw new BusinessException("未找到订阅回调端点");
        }
        return entity;
    }

    private void ensureEndpointAccessible(String endpointId, TenantContext context) {
        var endpoint = requireEndpoint(endpointId, context);
        if (!"ENABLED".equalsIgnoreCase(endpoint.getStatus())) {
            throw new BusinessException("回调端点未启用，请先启用后再创建订阅任务");
        }
    }

    private SubscriptionEndpointEntity resolveEndpointForApprovedApplication(DataApplicationOrderEntity order) {
        SubscriptionEndpointEntity endpoint = null;
        if (StringUtils.hasText(order.getSubscriptionEndpointId())) {
            endpoint = subscriptionEndpointMapper.selectOne(Wrappers.<SubscriptionEndpointEntity>lambdaQuery()
                    .eq(SubscriptionEndpointEntity::getEndpointId, order.getSubscriptionEndpointId())
                    .last("limit 1"));
        }
        if (endpoint == null && StringUtils.hasText(order.getTenantId())) {
            endpoint = subscriptionEndpointMapper.selectOne(Wrappers.<SubscriptionEndpointEntity>lambdaQuery()
                    .eq(SubscriptionEndpointEntity::getTenantId, order.getTenantId())
                    .eq(SubscriptionEndpointEntity::getStatus, "ENABLED")
                    .orderByAsc(SubscriptionEndpointEntity::getId)
                    .last("limit 1"));
        }
        if (endpoint == null) {
            endpoint = subscriptionEndpointMapper.selectOne(Wrappers.<SubscriptionEndpointEntity>lambdaQuery()
                    .eq(SubscriptionEndpointEntity::getStatus, "ENABLED")
                    .orderByAsc(SubscriptionEndpointEntity::getId)
                    .last("limit 1"));
        }
        if (endpoint == null) {
            throw new BusinessException("未找到可用的订阅回调端点");
        }
        if (!"ENABLED".equalsIgnoreCase(endpoint.getStatus())) {
            throw new BusinessException("订阅回调端点未启用");
        }
        return endpoint;
    }

    private SubscriptionTaskVO toTaskVO(SubscriptionTaskEntity entity) {
        return new SubscriptionTaskVO(
                entity.getSubscriptionTaskId(),
                entity.getApplicationOrderNo(),
                entity.getAssetName(),
                entity.getEndpointId(),
                entity.getScheduleExpression(),
                entity.getStatus(),
                entity.getCreator(),
                entity.getSettlementId(),
                entity.getRewardStatus(),
                entity.getLastExecutionAt() == null ? "-" : entity.getLastExecutionAt().format(DISPLAY_TIME_FORMATTER));
    }

    private SubscriptionEndpointVO toEndpointVO(SubscriptionEndpointEntity entity) {
        return new SubscriptionEndpointVO(
                entity.getEndpointId(),
                entity.getEndpointName(),
                entity.getCallbackUrl(),
                entity.getStatus(),
                entity.getCreator(),
                entity.getUpdatedAt() == null ? "-" : entity.getUpdatedAt().format(DISPLAY_TIME_FORMATTER));
    }

    private SubscriptionCallbackLogVO toCallbackVO(SubscriptionCallbackLogEntity entity) {
        return new SubscriptionCallbackLogVO(
                entity.getCallbackLogId(),
                entity.getSubscriptionTaskId(),
                entity.getEndpointId(),
                entity.getCallbackUrl(),
                entity.getCallbackStatus(),
                entity.getRetryCount(),
                entity.getResponseSummary(),
                entity.getEventId(),
                entity.getIdempotencyKey(),
                entity.getSignatureAlgorithm(),
                entity.getSignatureValue(),
                entity.getRequestHeadersSummary(),
                entity.getNextRetryAt() == null ? "-" : entity.getNextRetryAt().format(DISPLAY_TIME_FORMATTER),
                entity.getCreatedAt() == null ? "-" : entity.getCreatedAt().format(DISPLAY_TIME_FORMATTER));
    }

    private int normalizePageNo(PageQueryDTO queryDTO) {
        return queryDTO == null || queryDTO.pageNo() == null || queryDTO.pageNo() <= 0 ? 1 : queryDTO.pageNo();
    }

    private int normalizePageSize(PageQueryDTO queryDTO) {
        return queryDTO == null || queryDTO.pageSize() == null || queryDTO.pageSize() <= 0 ? 10 : queryDTO.pageSize();
    }

    private boolean shouldFilterByTenant(TenantContext context) {
        return DataScopeSupport.shouldFilterByTenant(context);
    }
}
