package org.tds.enterprise.domain.subscription.infrastructure.persistence.repository;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Repository;
import org.springframework.util.StringUtils;
import org.tds.enterprise.domain.subscription.contract.dto.SubscriptionTaskSaveDTO;
import org.tds.enterprise.domain.subscription.contract.vo.SubscriptionCallbackLogVO;
import org.tds.enterprise.domain.subscription.contract.vo.SubscriptionTaskVO;
import org.tds.enterprise.domain.subscription.contract.vo.UsageRecordVO;
import org.tds.enterprise.domain.subscription.infrastructure.persistence.entity.SubscriptionCallbackLogEntity;
import org.tds.enterprise.domain.subscription.infrastructure.persistence.entity.SubscriptionDeliveryRecordEntity;
import org.tds.enterprise.domain.subscription.infrastructure.persistence.entity.SubscriptionTaskEntity;
import org.tds.enterprise.domain.subscription.infrastructure.persistence.mapper.SubscriptionCallbackLogMapper;
import org.tds.enterprise.domain.subscription.infrastructure.persistence.mapper.SubscriptionDeliveryRecordMapper;
import org.tds.enterprise.domain.subscription.infrastructure.persistence.mapper.SubscriptionTaskMapper;
import org.tds.enterprise.foundation.api.PageResult;
import org.tds.enterprise.foundation.contract.dto.PageQueryDTO;

/**
 * 订阅域仓储。
 */
@Repository
public class SubscriptionRepository {
    private static final DateTimeFormatter DISPLAY_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final SubscriptionTaskMapper subscriptionTaskMapper;
    private final SubscriptionDeliveryRecordMapper subscriptionDeliveryRecordMapper;
    private final SubscriptionCallbackLogMapper subscriptionCallbackLogMapper;

    public SubscriptionRepository(
            SubscriptionTaskMapper subscriptionTaskMapper,
            SubscriptionDeliveryRecordMapper subscriptionDeliveryRecordMapper,
            SubscriptionCallbackLogMapper subscriptionCallbackLogMapper) {
        this.subscriptionTaskMapper = subscriptionTaskMapper;
        this.subscriptionDeliveryRecordMapper = subscriptionDeliveryRecordMapper;
        this.subscriptionCallbackLogMapper = subscriptionCallbackLogMapper;
    }

    public PageResult<SubscriptionTaskVO> pageTasks(PageQueryDTO queryDTO) {
        var pageNo = queryDTO == null || queryDTO.pageNo() == null || queryDTO.pageNo() <= 0 ? 1 : queryDTO.pageNo();
        var pageSize = queryDTO == null || queryDTO.pageSize() == null || queryDTO.pageSize() <= 0 ? 10 : queryDTO.pageSize();
        var page = new Page<SubscriptionTaskEntity>(pageNo, pageSize);
        var result = subscriptionTaskMapper.selectPage(page, Wrappers.<SubscriptionTaskEntity>lambdaQuery()
                .like(queryDTO != null && StringUtils.hasText(queryDTO.keyword()), SubscriptionTaskEntity::getAssetName, queryDTO.keyword())
                .eq(queryDTO != null && StringUtils.hasText(queryDTO.status()), SubscriptionTaskEntity::getStatus, queryDTO.status())
                .orderByDesc(SubscriptionTaskEntity::getUpdatedAt));
        return PageResult.of(result.getRecords().stream().map(this::toTaskVO).toList(), result.getTotal(), pageNo, pageSize);
    }

    public SubscriptionTaskVO saveTask(SubscriptionTaskSaveDTO command, String creator) {
        var entity = new SubscriptionTaskEntity();
        entity.setSubscriptionTaskId(command.subscriptionTaskId() == null || command.subscriptionTaskId().isBlank() ? "sub-" + UUID.randomUUID().toString().substring(0, 8) : command.subscriptionTaskId());
        entity.setApplicationOrderNo(command.applicationOrderNo());
        entity.setAssetName(command.assetName());
        entity.setEndpointId(command.endpointId());
        entity.setScheduleExpression(command.scheduleExpression());
        entity.setStatus("RUNNING");
        entity.setCreator(creator);
        subscriptionTaskMapper.insert(entity);
        return toTaskVO(entity);
    }

    public SubscriptionTaskEntity findTaskEntity(String subscriptionTaskId) {
        return subscriptionTaskMapper.selectOne(Wrappers.<SubscriptionTaskEntity>lambdaQuery()
                .eq(SubscriptionTaskEntity::getSubscriptionTaskId, subscriptionTaskId)
                .last("limit 1"));
    }

    public SubscriptionTaskVO updateStatus(String subscriptionTaskId, String status) {
        var entity = findTaskEntity(subscriptionTaskId);
        entity.setStatus(status);
        entity.setUpdatedAt(LocalDateTime.now());
        subscriptionTaskMapper.updateById(entity);
        return toTaskVO(entity);
    }

    public SubscriptionCallbackLogVO executeNow(String subscriptionTaskId) {
        var task = findTaskEntity(subscriptionTaskId);
        task.setLastExecutionAt(LocalDateTime.now());
        task.setUpdatedAt(LocalDateTime.now());
        subscriptionTaskMapper.updateById(task);

        var delivery = new SubscriptionDeliveryRecordEntity();
        delivery.setDeliveryId("delivery-" + UUID.randomUUID().toString().substring(0, 8));
        delivery.setSubscriptionTaskId(subscriptionTaskId);
        delivery.setDeliveryStatus("SUCCESS");
        delivery.setPayloadSummary("已执行一次订阅推送");
        delivery.setDeliveredAt(LocalDateTime.now());
        subscriptionDeliveryRecordMapper.insert(delivery);

        var callback = new SubscriptionCallbackLogEntity();
        callback.setCallbackLogId("callback-" + UUID.randomUUID().toString().substring(0, 8));
        callback.setSubscriptionTaskId(subscriptionTaskId);
        callback.setEndpointId(task.getEndpointId());
        callback.setCallbackStatus("SUCCESS");
        callback.setRetryCount(0);
        callback.setResponseSummary("HTTP 200");
        callback.setCreatedAt(LocalDateTime.now());
        subscriptionCallbackLogMapper.insert(callback);
        return toCallbackVO(callback);
    }

    public PageResult<SubscriptionCallbackLogVO> pageCallbackLogs(PageQueryDTO queryDTO) {
        var pageNo = queryDTO == null || queryDTO.pageNo() == null || queryDTO.pageNo() <= 0 ? 1 : queryDTO.pageNo();
        var pageSize = queryDTO == null || queryDTO.pageSize() == null || queryDTO.pageSize() <= 0 ? 10 : queryDTO.pageSize();
        var page = new Page<SubscriptionCallbackLogEntity>(pageNo, pageSize);
        var result = subscriptionCallbackLogMapper.selectPage(page, Wrappers.<SubscriptionCallbackLogEntity>lambdaQuery()
                .orderByDesc(SubscriptionCallbackLogEntity::getCreatedAt));
        return PageResult.of(result.getRecords().stream().map(this::toCallbackVO).toList(), result.getTotal(), pageNo, pageSize);
    }

    public SubscriptionCallbackLogVO retryCallback(String callbackLogId) {
        var entity = subscriptionCallbackLogMapper.selectOne(Wrappers.<SubscriptionCallbackLogEntity>lambdaQuery()
                .eq(SubscriptionCallbackLogEntity::getCallbackLogId, callbackLogId)
                .last("limit 1"));
        entity.setRetryCount(entity.getRetryCount() == null ? 1 : entity.getRetryCount() + 1);
        entity.setCallbackStatus("SUCCESS");
        entity.setResponseSummary("HTTP 200 - RETRY");
        subscriptionCallbackLogMapper.updateById(entity);
        return toCallbackVO(entity);
    }

    public List<UsageRecordVO> listSubscriptionUsageRecords() {
        return subscriptionDeliveryRecordMapper.selectList(Wrappers.<SubscriptionDeliveryRecordEntity>lambdaQuery()
                        .orderByDesc(SubscriptionDeliveryRecordEntity::getDeliveredAt))
                .stream()
                .map(record -> new UsageRecordVO(
                        record.getDeliveryId(),
                        "SUBSCRIPTION",
                        record.getSubscriptionTaskId(),
                        record.getSubscriptionTaskId(),
                        record.getDeliveryStatus(),
                        record.getPayloadSummary(),
                        record.getDeliveredAt() == null ? "-" : record.getDeliveredAt().format(DISPLAY_TIME_FORMATTER)))
                .toList();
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
                entity.getLastExecutionAt() == null ? "-" : entity.getLastExecutionAt().format(DISPLAY_TIME_FORMATTER));
    }

    private SubscriptionCallbackLogVO toCallbackVO(SubscriptionCallbackLogEntity entity) {
        return new SubscriptionCallbackLogVO(
                entity.getCallbackLogId(),
                entity.getSubscriptionTaskId(),
                entity.getEndpointId(),
                entity.getCallbackStatus(),
                entity.getRetryCount(),
                entity.getResponseSummary(),
                entity.getCreatedAt() == null ? "-" : entity.getCreatedAt().format(DISPLAY_TIME_FORMATTER));
    }
}
