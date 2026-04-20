package org.tds.enterprise.domain.workflow.infrastructure.persistence.repository;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import org.springframework.stereotype.Repository;
import org.springframework.util.StringUtils;
import org.tds.enterprise.domain.portal.infrastructure.persistence.entity.WorkflowTaskEntity;
import org.tds.enterprise.domain.portal.infrastructure.persistence.mapper.WorkflowTaskMapper;
import org.tds.enterprise.domain.workflow.contract.vo.WorkflowActionRecordVO;
import org.tds.enterprise.domain.workflow.contract.vo.WorkflowInstanceVO;
import org.tds.enterprise.domain.workflow.infrastructure.persistence.entity.WorkflowActionRecordEntity;
import org.tds.enterprise.domain.workflow.infrastructure.persistence.entity.WorkflowInstanceEntity;
import org.tds.enterprise.domain.workflow.infrastructure.persistence.mapper.WorkflowActionRecordMapper;
import org.tds.enterprise.domain.workflow.infrastructure.persistence.mapper.WorkflowInstanceMapper;
import org.tds.enterprise.foundation.api.PageResult;
import org.tds.enterprise.foundation.contract.dto.PageQueryDTO;
import org.tds.enterprise.foundation.tenant.TenantContext;

/**
 * 工作流仓储。
 */
@Repository
public class WorkflowRepository {
    private static final DateTimeFormatter DISPLAY_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final WorkflowInstanceMapper workflowInstanceMapper;
    private final WorkflowActionRecordMapper workflowActionRecordMapper;
    private final WorkflowTaskMapper workflowTaskMapper;

    public WorkflowRepository(
            WorkflowInstanceMapper workflowInstanceMapper,
            WorkflowActionRecordMapper workflowActionRecordMapper,
            WorkflowTaskMapper workflowTaskMapper) {
        this.workflowInstanceMapper = workflowInstanceMapper;
        this.workflowActionRecordMapper = workflowActionRecordMapper;
        this.workflowTaskMapper = workflowTaskMapper;
    }

    public WorkflowInstanceEntity createInstance(
            String businessType,
            String businessId,
            String templateCode,
            String currentStage,
            String initiator,
            String tenantId) {
        var entity = new WorkflowInstanceEntity();
        entity.setInstanceId("wf-" + UUID.randomUUID().toString().substring(0, 8));
        entity.setTenantId(tenantId);
        entity.setBusinessType(businessType);
        entity.setBusinessId(businessId);
        entity.setTemplateCode(templateCode);
        entity.setCurrentStage(currentStage);
        entity.setStatus("IN_PROGRESS");
        entity.setInitiator(initiator);
        entity.setStartedAt(LocalDateTime.now());
        workflowInstanceMapper.insert(entity);
        return entity;
    }

    public WorkflowTaskEntity createTask(String orderNo, String tenantId, String assetName, String stage, String assignee, String priority) {
        var task = new WorkflowTaskEntity();
        task.setTaskId("TASK-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase(Locale.ROOT));
        task.setTenantId(tenantId);
        task.setOrderNo(orderNo);
        task.setAssetName(assetName);
        task.setStage(stage);
        task.setAssignee(assignee);
        task.setPriority(priority);
        task.setCreatedAt(LocalDateTime.now());
        workflowTaskMapper.insert(task);
        return task;
    }

    public WorkflowTaskEntity findTask(String taskId) {
        return workflowTaskMapper.selectOne(Wrappers.<WorkflowTaskEntity>lambdaQuery()
                .eq(WorkflowTaskEntity::getTaskId, taskId)
                .last("limit 1"));
    }

    public void updateTaskAssignee(String taskId, String assignee) {
        var entity = findTask(taskId);
        entity.setAssignee(assignee);
        workflowTaskMapper.updateById(entity);
    }

    public void deleteTask(String taskId) {
        workflowTaskMapper.delete(Wrappers.<WorkflowTaskEntity>lambdaQuery().eq(WorkflowTaskEntity::getTaskId, taskId));
    }

    public WorkflowInstanceEntity findInstanceByBusinessId(String businessId) {
        return workflowInstanceMapper.selectOne(Wrappers.<WorkflowInstanceEntity>lambdaQuery()
                .eq(WorkflowInstanceEntity::getBusinessId, businessId)
                .orderByDesc(WorkflowInstanceEntity::getStartedAt)
                .last("limit 1"));
    }

    public WorkflowInstanceEntity findInstance(String instanceId) {
        return workflowInstanceMapper.selectOne(Wrappers.<WorkflowInstanceEntity>lambdaQuery()
                .eq(WorkflowInstanceEntity::getInstanceId, instanceId)
                .last("limit 1"));
    }

    public void updateInstanceStage(String instanceId, String stage, String status) {
        var entity = workflowInstanceMapper.selectOne(Wrappers.<WorkflowInstanceEntity>lambdaQuery()
                .eq(WorkflowInstanceEntity::getInstanceId, instanceId)
                .last("limit 1"));
        entity.setCurrentStage(stage);
        entity.setStatus(status);
        if (!"IN_PROGRESS".equals(status)) {
            entity.setFinishedAt(LocalDateTime.now());
        }
        workflowInstanceMapper.updateById(entity);
    }

    public void saveAction(String instanceId, String taskId, String actionType, String operatorName, String comment, String targetAssignee) {
        var entity = new WorkflowActionRecordEntity();
        entity.setActionId("action-" + UUID.randomUUID().toString().substring(0, 8));
        entity.setInstanceId(instanceId);
        entity.setTaskId(taskId);
        entity.setActionType(actionType);
        entity.setOperatorName(operatorName);
        entity.setActionComment(comment);
        entity.setTargetAssignee(targetAssignee);
        entity.setCreatedAt(LocalDateTime.now());
        workflowActionRecordMapper.insert(entity);
    }

    public PageResult<WorkflowInstanceVO> pageInstances(PageQueryDTO queryDTO, TenantContext context) {
        var pageNo = queryDTO == null || queryDTO.pageNo() == null || queryDTO.pageNo() <= 0 ? 1 : queryDTO.pageNo();
        var pageSize = queryDTO == null || queryDTO.pageSize() == null || queryDTO.pageSize() <= 0 ? 10 : queryDTO.pageSize();
        var page = new Page<WorkflowInstanceEntity>(pageNo, pageSize);
        var result = workflowInstanceMapper.selectPage(page, Wrappers.<WorkflowInstanceEntity>lambdaQuery()
                .eq(shouldFilterByTenant(context), WorkflowInstanceEntity::getTenantId, context.tenantId())
                .orderByDesc(WorkflowInstanceEntity::getStartedAt));
        return PageResult.of(result.getRecords().stream().map(this::toWorkflowInstanceVO).toList(), result.getTotal(), pageNo, pageSize);
    }

    public PageResult<WorkflowInstanceVO> pageInitiatedInstances(PageQueryDTO queryDTO, TenantContext context, String initiator) {
        var pageNo = queryDTO == null || queryDTO.pageNo() == null || queryDTO.pageNo() <= 0 ? 1 : queryDTO.pageNo();
        var pageSize = queryDTO == null || queryDTO.pageSize() == null || queryDTO.pageSize() <= 0 ? 10 : queryDTO.pageSize();
        var page = new Page<WorkflowInstanceEntity>(pageNo, pageSize);
        var result = workflowInstanceMapper.selectPage(page, Wrappers.<WorkflowInstanceEntity>lambdaQuery()
                .eq(shouldFilterByTenant(context), WorkflowInstanceEntity::getTenantId, context.tenantId())
                .eq(WorkflowInstanceEntity::getInitiator, initiator)
                .orderByDesc(WorkflowInstanceEntity::getStartedAt));
        return PageResult.of(result.getRecords().stream().map(this::toWorkflowInstanceVO).toList(), result.getTotal(), pageNo, pageSize);
    }

    public PageResult<WorkflowInstanceVO> pageCompletedInstances(PageQueryDTO queryDTO, TenantContext context, String operatorName) {
        var pageNo = queryDTO == null || queryDTO.pageNo() == null || queryDTO.pageNo() <= 0 ? 1 : queryDTO.pageNo();
        var pageSize = queryDTO == null || queryDTO.pageSize() == null || queryDTO.pageSize() <= 0 ? 10 : queryDTO.pageSize();
        var actionRecords = workflowActionRecordMapper.selectList(Wrappers.<WorkflowActionRecordEntity>lambdaQuery()
                .eq(WorkflowActionRecordEntity::getOperatorName, operatorName)
                .orderByDesc(WorkflowActionRecordEntity::getCreatedAt));
        var instanceIds = actionRecords.stream()
                .map(WorkflowActionRecordEntity::getInstanceId)
                .filter(StringUtils::hasText)
                .collect(java.util.stream.Collectors.toCollection(LinkedHashSet::new));
        if (instanceIds.isEmpty()) {
            return PageResult.of(List.of(), 0, pageNo, pageSize);
        }
        var instances = workflowInstanceMapper.selectList(Wrappers.<WorkflowInstanceEntity>lambdaQuery()
                        .in(WorkflowInstanceEntity::getInstanceId, instanceIds)
                        .ne(WorkflowInstanceEntity::getStatus, "IN_PROGRESS"))
                .stream()
                .filter(instance -> !shouldFilterByTenant(context) || context.tenantId().equals(instance.getTenantId()))
                .sorted((left, right) -> compareDateTime(right.getFinishedAt(), left.getFinishedAt()))
                .toList();
        return toWorkflowInstancePage(instances, pageNo, pageSize);
    }

    public List<WorkflowActionRecordVO> listActions(String instanceId) {
        return workflowActionRecordMapper.selectList(Wrappers.<WorkflowActionRecordEntity>lambdaQuery()
                        .eq(WorkflowActionRecordEntity::getInstanceId, instanceId)
                        .orderByDesc(WorkflowActionRecordEntity::getCreatedAt))
                .stream()
                .map(this::toActionRecordVO)
                .toList();
    }

    private PageResult<WorkflowInstanceVO> toWorkflowInstancePage(List<WorkflowInstanceEntity> entities, int pageNo, int pageSize) {
        var total = entities.size();
        var startIndex = Math.max(0, (pageNo - 1) * pageSize);
        var endIndex = Math.min(total, startIndex + pageSize);
        if (startIndex >= total) {
            return PageResult.of(List.of(), total, pageNo, pageSize);
        }
        return PageResult.of(
                entities.subList(startIndex, endIndex).stream().map(this::toWorkflowInstanceVO).toList(),
                total,
                pageNo,
                pageSize);
    }

    private WorkflowInstanceVO toWorkflowInstanceVO(WorkflowInstanceEntity entity) {
        return new WorkflowInstanceVO(
                entity.getInstanceId(),
                entity.getBusinessType(),
                entity.getBusinessId(),
                entity.getTemplateCode(),
                entity.getCurrentStage(),
                entity.getStatus(),
                entity.getInitiator(),
                entity.getStartedAt() == null ? "-" : entity.getStartedAt().format(DISPLAY_TIME_FORMATTER),
                entity.getFinishedAt() == null ? "-" : entity.getFinishedAt().format(DISPLAY_TIME_FORMATTER));
    }

    private WorkflowActionRecordVO toActionRecordVO(WorkflowActionRecordEntity entity) {
        return new WorkflowActionRecordVO(
                entity.getActionId(),
                entity.getInstanceId(),
                entity.getTaskId(),
                entity.getActionType(),
                entity.getOperatorName(),
                entity.getActionComment(),
                entity.getTargetAssignee(),
                entity.getCreatedAt() == null ? "-" : entity.getCreatedAt().format(DISPLAY_TIME_FORMATTER));
    }

    private boolean shouldFilterByTenant(TenantContext context) {
        return context != null && StringUtils.hasText(context.tenantId()) && !context.roleCodes().contains("ROLE_PLATFORM_ADMIN");
    }

    private int compareDateTime(LocalDateTime left, LocalDateTime right) {
        if (left == null && right == null) {
            return 0;
        }
        if (left == null) {
            return -1;
        }
        if (right == null) {
            return 1;
        }
        return left.compareTo(right);
    }
}
