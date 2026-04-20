package org.tds.enterprise.foundation.integration.retry.persistence.repository;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Repository;
import org.springframework.util.StringUtils;
import org.tds.enterprise.foundation.api.PageResult;
import org.tds.enterprise.foundation.contract.dto.PageQueryDTO;
import org.tds.enterprise.foundation.exception.BusinessException;
import org.tds.enterprise.foundation.integration.retry.contract.vo.IntegrationRetryTaskVO;
import org.tds.enterprise.foundation.integration.retry.persistence.entity.IntegrationRetryTaskEntity;
import org.tds.enterprise.foundation.integration.retry.persistence.mapper.IntegrationRetryTaskMapper;

/**
 * 集成补偿任务仓储。
 */
@Repository
public class IntegrationRetryTaskRepository {
    private static final DateTimeFormatter DISPLAY_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final IntegrationRetryTaskMapper integrationRetryTaskMapper;

    public IntegrationRetryTaskRepository(IntegrationRetryTaskMapper integrationRetryTaskMapper) {
        this.integrationRetryTaskMapper = integrationRetryTaskMapper;
    }

    /**
     * 同一业务同一补偿类型只保留一条活动任务，避免重复创建。
     */
    public IntegrationRetryTaskEntity saveOrUpdatePending(
            String taskType,
            String businessType,
            String businessId,
            String requestPayload,
            String errorMessage,
            int maxRetryCount,
            LocalDateTime nextRetryAt) {
        var entity = integrationRetryTaskMapper.selectOne(Wrappers.<IntegrationRetryTaskEntity>lambdaQuery()
                .eq(IntegrationRetryTaskEntity::getTaskType, taskType)
                .eq(IntegrationRetryTaskEntity::getBusinessId, businessId)
                .in(IntegrationRetryTaskEntity::getTaskStatus, List.of("PENDING", "FAILED"))
                .orderByDesc(IntegrationRetryTaskEntity::getUpdatedAt)
                .last("limit 1"));
        if (entity == null) {
            entity = new IntegrationRetryTaskEntity();
            entity.setRetryTaskId("retry-" + UUID.randomUUID().toString().substring(0, 8));
            entity.setOutboxEventId("outbox-" + UUID.randomUUID().toString().substring(0, 8));
            entity.setTaskType(taskType);
            entity.setBusinessType(businessType);
            entity.setBusinessId(businessId);
            entity.setRetryCount(0);
            entity.setCreatedAt(LocalDateTime.now());
        }
        entity.setRequestPayload(requestPayload);
        entity.setTaskStatus("PENDING");
        if (!StringUtils.hasText(entity.getOutboxEventId())) {
            entity.setOutboxEventId("outbox-" + UUID.randomUUID().toString().substring(0, 8));
        }
        entity.setMaxRetryCount(maxRetryCount);
        entity.setNextRetryAt(nextRetryAt);
        entity.setLastErrorMessage(errorMessage);
        entity.setDeadLetterReason(null);
        entity.setDeadLetterAt(null);
        entity.setUpdatedAt(LocalDateTime.now());
        if (entity.getId() == null) {
            integrationRetryTaskMapper.insert(entity);
        } else {
            integrationRetryTaskMapper.updateById(entity);
        }
        return entity;
    }

    public List<IntegrationRetryTaskEntity> listDueTasks(int limit) {
        return integrationRetryTaskMapper.selectList(Wrappers.<IntegrationRetryTaskEntity>lambdaQuery()
                .eq(IntegrationRetryTaskEntity::getTaskStatus, "PENDING")
                .le(IntegrationRetryTaskEntity::getNextRetryAt, LocalDateTime.now())
                .orderByAsc(IntegrationRetryTaskEntity::getNextRetryAt)
                .last("limit " + limit));
    }

    public PageResult<IntegrationRetryTaskVO> page(PageQueryDTO queryDTO) {
        var pageNo = queryDTO == null || queryDTO.pageNo() == null || queryDTO.pageNo() <= 0 ? 1 : queryDTO.pageNo();
        var pageSize = queryDTO == null || queryDTO.pageSize() == null || queryDTO.pageSize() <= 0 ? 10 : queryDTO.pageSize();
        var page = new Page<IntegrationRetryTaskEntity>(pageNo, pageSize);
        var result = integrationRetryTaskMapper.selectPage(page, Wrappers.<IntegrationRetryTaskEntity>lambdaQuery()
                .and(queryDTO != null && StringUtils.hasText(queryDTO.keyword()), wrapper -> wrapper
                        .like(IntegrationRetryTaskEntity::getBusinessId, queryDTO.keyword())
                        .or()
                        .like(IntegrationRetryTaskEntity::getTaskType, queryDTO.keyword())
                        .or()
                        .like(IntegrationRetryTaskEntity::getBusinessType, queryDTO.keyword()))
                .eq(queryDTO != null && StringUtils.hasText(queryDTO.status()), IntegrationRetryTaskEntity::getTaskStatus, queryDTO.status())
                .orderByDesc(IntegrationRetryTaskEntity::getUpdatedAt));
        return PageResult.of(result.getRecords().stream().map(this::toVO).toList(), result.getTotal(), pageNo, pageSize);
    }

    public IntegrationRetryTaskEntity findByRetryTaskId(String retryTaskId) {
        return integrationRetryTaskMapper.selectOne(Wrappers.<IntegrationRetryTaskEntity>lambdaQuery()
                .eq(IntegrationRetryTaskEntity::getRetryTaskId, retryTaskId)
                .last("limit 1"));
    }

    public IntegrationRetryTaskVO findVOByRetryTaskId(String retryTaskId) {
        var entity = findByRetryTaskId(retryTaskId);
        if (entity == null) {
            throw new BusinessException("未找到补偿任务");
        }
        return toVO(entity);
    }

    public IntegrationRetryTaskVO rescheduleNow(String retryTaskId) {
        var entity = findByRetryTaskId(retryTaskId);
        if (entity == null) {
            throw new BusinessException("未找到补偿任务");
        }
        entity.setTaskStatus("PENDING");
        entity.setNextRetryAt(LocalDateTime.now());
        entity.setDeadLetterReason(null);
        entity.setDeadLetterAt(null);
        entity.setUpdatedAt(LocalDateTime.now());
        integrationRetryTaskMapper.updateById(entity);
        return toVO(entity);
    }

    public void markProcessing(Long id) {
        var entity = integrationRetryTaskMapper.selectById(id);
        if (entity == null) {
            return;
        }
        entity.setTaskStatus("PROCESSING");
        entity.setUpdatedAt(LocalDateTime.now());
        integrationRetryTaskMapper.updateById(entity);
    }

    public void markSuccess(Long id) {
        if (id == null) {
            return;
        }
        integrationRetryTaskMapper.update(null, Wrappers.<IntegrationRetryTaskEntity>lambdaUpdate()
                .eq(IntegrationRetryTaskEntity::getId, id)
                .set(IntegrationRetryTaskEntity::getTaskStatus, "SUCCESS")
                .set(IntegrationRetryTaskEntity::getNextRetryAt, null)
                .set(IntegrationRetryTaskEntity::getLastErrorMessage, null)
                .set(IntegrationRetryTaskEntity::getUpdatedAt, LocalDateTime.now()));
    }

    public void markFailure(Long id, String errorMessage, long retryDelaySeconds) {
        var entity = integrationRetryTaskMapper.selectById(id);
        if (entity == null) {
            return;
        }
        var nextRetryCount = entity.getRetryCount() == null ? 1 : entity.getRetryCount() + 1;
        entity.setRetryCount(nextRetryCount);
        entity.setLastErrorMessage(errorMessage);
        entity.setUpdatedAt(LocalDateTime.now());
        if (entity.getMaxRetryCount() != null && nextRetryCount >= entity.getMaxRetryCount()) {
            entity.setTaskStatus("GAVE_UP");
            entity.setNextRetryAt(null);
            entity.setDeadLetterReason(errorMessage);
            entity.setDeadLetterAt(LocalDateTime.now());
        } else {
            entity.setTaskStatus("PENDING");
            entity.setNextRetryAt(LocalDateTime.now().plusSeconds(retryDelaySeconds));
        }
        integrationRetryTaskMapper.updateById(entity);
    }

    private IntegrationRetryTaskVO toVO(IntegrationRetryTaskEntity entity) {
        return new IntegrationRetryTaskVO(
                entity.getRetryTaskId(),
                entity.getOutboxEventId(),
                entity.getTaskType(),
                entity.getBusinessType(),
                entity.getBusinessId(),
                entity.getTaskStatus(),
                entity.getRetryCount(),
                entity.getMaxRetryCount(),
                entity.getNextRetryAt() == null ? "-" : entity.getNextRetryAt().format(DISPLAY_TIME_FORMATTER),
                entity.getLastErrorMessage(),
                entity.getDeadLetterReason(),
                entity.getDeadLetterAt() == null ? "-" : entity.getDeadLetterAt().format(DISPLAY_TIME_FORMATTER),
                entity.getUpdatedAt() == null ? "-" : entity.getUpdatedAt().format(DISPLAY_TIME_FORMATTER));
    }
}
