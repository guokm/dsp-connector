package org.tds.enterprise.domain.portal.infrastructure.persistence.repository;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.tds.enterprise.domain.portal.contract.vo.ApplicationOrderSummaryVO;
import org.tds.enterprise.domain.portal.contract.vo.AssetPublishSummaryVO;
import org.tds.enterprise.domain.portal.contract.vo.WorkflowTaskSummaryVO;
import org.tds.enterprise.domain.portal.infrastructure.persistence.entity.AssetPublishOrderEntity;
import org.tds.enterprise.domain.portal.infrastructure.persistence.entity.DataApplicationOrderEntity;
import org.tds.enterprise.domain.portal.infrastructure.persistence.entity.PartnerOrgInfoEntity;
import org.tds.enterprise.domain.portal.infrastructure.persistence.entity.WorkflowTaskEntity;
import org.tds.enterprise.domain.portal.infrastructure.persistence.mapper.AssetPublishOrderMapper;
import org.tds.enterprise.domain.portal.infrastructure.persistence.mapper.DataApplicationOrderMapper;
import org.tds.enterprise.domain.portal.infrastructure.persistence.mapper.PartnerOrgInfoMapper;
import org.tds.enterprise.domain.portal.infrastructure.persistence.mapper.WorkflowTaskMapper;
import org.tds.enterprise.foundation.api.PageResult;
import org.tds.enterprise.foundation.tenant.DataScopeSupport;
import org.tds.enterprise.foundation.tenant.TenantContext;

/**
 * 门户业务仓储。
 */
@Repository
public class PortalRepository {
    private static final DateTimeFormatter DISPLAY_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final AssetPublishOrderMapper assetPublishOrderMapper;
    private final DataApplicationOrderMapper dataApplicationOrderMapper;
    private final WorkflowTaskMapper workflowTaskMapper;
    private final PartnerOrgInfoMapper partnerOrgInfoMapper;

    public PortalRepository(
            AssetPublishOrderMapper assetPublishOrderMapper,
            DataApplicationOrderMapper dataApplicationOrderMapper,
            WorkflowTaskMapper workflowTaskMapper,
            PartnerOrgInfoMapper partnerOrgInfoMapper) {
        this.assetPublishOrderMapper = assetPublishOrderMapper;
        this.dataApplicationOrderMapper = dataApplicationOrderMapper;
        this.workflowTaskMapper = workflowTaskMapper;
        this.partnerOrgInfoMapper = partnerOrgInfoMapper;
    }

    public PageResult<AssetPublishSummaryVO> pagePublishOrders(int pageNo, int pageSize, TenantContext context) {
        var page = new Page<AssetPublishOrderEntity>(pageNo, pageSize);
        var wrapper = Wrappers.<AssetPublishOrderEntity>lambdaQuery()
                .eq(DataScopeSupport.shouldFilterByTenant(context), AssetPublishOrderEntity::getTenantId, context.tenantId())
                .eq(DataScopeSupport.shouldFilterByOrg(context), AssetPublishOrderEntity::getOrgId, context.orgId())
                .eq(DataScopeSupport.shouldFilterBySelf(context), AssetPublishOrderEntity::getSubmitter, context.displayName())
                .orderByDesc(AssetPublishOrderEntity::getUpdatedAt);
        var result = assetPublishOrderMapper.selectPage(page, wrapper);
        return PageResult.of(result.getRecords().stream().map(this::toPublishSummary).toList(), result.getTotal(), pageNo, pageSize);
    }

    public PageResult<ApplicationOrderSummaryVO> pageApplications(int pageNo, int pageSize, TenantContext context) {
        var page = new Page<DataApplicationOrderEntity>(pageNo, pageSize);
        var wrapper = Wrappers.<DataApplicationOrderEntity>lambdaQuery()
                .eq(DataScopeSupport.shouldFilterByTenant(context), DataApplicationOrderEntity::getTenantId, context.tenantId())
                .eq(DataScopeSupport.shouldFilterByOrg(context), DataApplicationOrderEntity::getOrgId, context.orgId())
                .eq(DataScopeSupport.shouldFilterBySelf(context), DataApplicationOrderEntity::getApplicant, context.displayName())
                .orderByDesc(DataApplicationOrderEntity::getUpdatedAt);
        var result = dataApplicationOrderMapper.selectPage(page, wrapper);
        return PageResult.of(result.getRecords().stream().map(this::toApplicationSummary).toList(), result.getTotal(), pageNo, pageSize);
    }

    public PageResult<WorkflowTaskSummaryVO> pageTodoTasks(int pageNo, int pageSize, String assignee, TenantContext context) {
        var page = new Page<WorkflowTaskEntity>(pageNo, pageSize);
        var wrapper = Wrappers.<WorkflowTaskEntity>lambdaQuery()
                .eq(DataScopeSupport.shouldFilterByTenant(context), WorkflowTaskEntity::getTenantId, context.tenantId())
                .eq(StringUtils.hasText(assignee), WorkflowTaskEntity::getAssignee, assignee)
                .orderByDesc(WorkflowTaskEntity::getCreatedAt);
        var result = workflowTaskMapper.selectPage(page, wrapper);
        return PageResult.of(result.getRecords().stream().map(this::toWorkflowSummary).toList(), result.getTotal(), pageNo, pageSize);
    }

    public AssetPublishOrderEntity findPublishOrderEntity(String publishOrderNo) {
        return assetPublishOrderMapper.selectOne(Wrappers.<AssetPublishOrderEntity>lambdaQuery()
                .eq(AssetPublishOrderEntity::getPublishOrderNo, publishOrderNo)
                .last("limit 1"));
    }

    public AssetPublishOrderEntity findPublishOrderEntity(String publishOrderNo, TenantContext context) {
        return assetPublishOrderMapper.selectOne(Wrappers.<AssetPublishOrderEntity>lambdaQuery()
                .eq(AssetPublishOrderEntity::getPublishOrderNo, publishOrderNo)
                .eq(DataScopeSupport.shouldFilterByTenant(context), AssetPublishOrderEntity::getTenantId, context.tenantId())
                .eq(DataScopeSupport.shouldFilterByOrg(context), AssetPublishOrderEntity::getOrgId, context.orgId())
                .eq(DataScopeSupport.shouldFilterBySelf(context), AssetPublishOrderEntity::getSubmitter, context.displayName())
                .last("limit 1"));
    }

    public AssetPublishOrderEntity findLatestPublishOrderByAssetName(String assetName) {
        if (!StringUtils.hasText(assetName)) {
            return null;
        }
        return assetPublishOrderMapper.selectOne(Wrappers.<AssetPublishOrderEntity>lambdaQuery()
                .eq(AssetPublishOrderEntity::getAssetName, assetName)
                .orderByDesc(AssetPublishOrderEntity::getUpdatedAt)
                .last("limit 1"));
    }

    public DataApplicationOrderEntity findApplicationOrderEntity(String applicationOrderNo) {
        return dataApplicationOrderMapper.selectOne(Wrappers.<DataApplicationOrderEntity>lambdaQuery()
                .eq(DataApplicationOrderEntity::getApplicationOrderNo, applicationOrderNo)
                .last("limit 1"));
    }

    public DataApplicationOrderEntity findApplicationOrderEntity(String applicationOrderNo, TenantContext context) {
        return dataApplicationOrderMapper.selectOne(Wrappers.<DataApplicationOrderEntity>lambdaQuery()
                .eq(DataApplicationOrderEntity::getApplicationOrderNo, applicationOrderNo)
                .eq(DataScopeSupport.shouldFilterByTenant(context), DataApplicationOrderEntity::getTenantId, context.tenantId())
                .eq(DataScopeSupport.shouldFilterByOrg(context), DataApplicationOrderEntity::getOrgId, context.orgId())
                .eq(DataScopeSupport.shouldFilterBySelf(context), DataApplicationOrderEntity::getApplicant, context.displayName())
                .last("limit 1"));
    }

    public void updatePublishOrderStatus(String publishOrderNo, String approvalStatus, String publishStatus) {
        var entity = findPublishOrderEntity(publishOrderNo);
        if (entity != null) {
            entity.setApprovalStatus(approvalStatus);
            entity.setPublishStatus(publishStatus);
            entity.setUpdatedAt(LocalDateTime.now());
            assetPublishOrderMapper.updateById(entity);
        }
    }

    public void updatePublishIntegrationResult(
            String publishOrderNo,
            String publishStatus,
            String integrationStatus,
            String assetId,
            String policyId,
            String contractDefinitionIds,
            String errorMessage) {
        var entity = findPublishOrderEntity(publishOrderNo);
        if (entity == null) {
            return;
        }
        entity.setPublishStatus(publishStatus);
        entity.setIntegrationStatus(integrationStatus);
        entity.setAssetId(assetId);
        entity.setPolicyId(policyId);
        entity.setContractDefinitionIds(contractDefinitionIds);
        entity.setPublishErrorMessage(errorMessage);
        entity.setUpdatedAt(LocalDateTime.now());
        assetPublishOrderMapper.updateById(entity);
    }

    public void updateApplicationOrderStatus(String applicationOrderNo, String approvalStatus, String executionStatus) {
        var entity = findApplicationOrderEntity(applicationOrderNo);
        if (entity != null) {
            entity.setApprovalStatus(approvalStatus);
            entity.setExecutionStatus(executionStatus);
            entity.setUpdatedAt(LocalDateTime.now());
            dataApplicationOrderMapper.updateById(entity);
        }
    }

    public void updateApplicationIntegrationResult(
            String applicationOrderNo,
            String executionStatus,
            String executionMessage,
            String assetId,
            String negotiationId,
            String contractId,
            String transferId) {
        var entity = findApplicationOrderEntity(applicationOrderNo);
        if (entity == null) {
            return;
        }
        entity.setExecutionStatus(executionStatus);
        entity.setExecutionMessage(executionMessage);
        entity.setAssetId(assetId);
        entity.setNegotiationId(negotiationId);
        entity.setContractId(contractId);
        entity.setTransferId(transferId);
        entity.setUpdatedAt(LocalDateTime.now());
        dataApplicationOrderMapper.updateById(entity);
    }

    public void updateApplicationSubscriptionResult(
            String applicationOrderNo,
            String executionStatus,
            String executionMessage,
            String subscriptionTaskId) {
        var entity = findApplicationOrderEntity(applicationOrderNo);
        if (entity == null) {
            return;
        }
        entity.setExecutionStatus(executionStatus);
        entity.setExecutionMessage(executionMessage);
        entity.setSubscriptionTaskId(subscriptionTaskId);
        entity.setUpdatedAt(LocalDateTime.now());
        dataApplicationOrderMapper.updateById(entity);
    }

    public void updateApplicationSettlementResult(String applicationOrderNo, String settlementId, String rewardStatus) {
        var entity = findApplicationOrderEntity(applicationOrderNo);
        if (entity == null) {
            return;
        }
        entity.setSettlementId(settlementId);
        entity.setRewardStatus(rewardStatus);
        entity.setUpdatedAt(LocalDateTime.now());
        dataApplicationOrderMapper.updateById(entity);
    }

    public void updateApplicationTrustResult(
            String applicationOrderNo,
            String trustedCredentialId,
            String stsGrantId,
            String trustStatus) {
        var entity = findApplicationOrderEntity(applicationOrderNo);
        if (entity == null) {
            return;
        }
        entity.setTrustedCredentialId(trustedCredentialId);
        entity.setStsGrantId(stsGrantId);
        entity.setTrustStatus(trustStatus);
        entity.setUpdatedAt(LocalDateTime.now());
        dataApplicationOrderMapper.updateById(entity);
    }

    @Transactional
    public AssetPublishSummaryVO createPublishOrder(
            String assetName,
            String submitter,
            String tenantId,
            String orgId,
            String draftId,
            String policyTemplateCode,
            String contractTemplateCode) {
        var now = LocalDateTime.now();
        var entity = new AssetPublishOrderEntity();
        entity.setPublishOrderNo(nextBusinessNo("PUB"));
        entity.setTenantId(tenantId);
        entity.setOrgId(orgId);
        entity.setDraftId(draftId);
        entity.setAssetName(assetName);
        entity.setSubmitter(submitter);
        entity.setApprovalStatus("审批中");
        entity.setPublishStatus("未发布");
        entity.setPolicyTemplateCode(policyTemplateCode);
        entity.setContractTemplateCode(contractTemplateCode);
        entity.setIntegrationStatus("PENDING");
        entity.setUpdatedAt(now);
        assetPublishOrderMapper.insert(entity);

        createWorkflowTask(entity.getPublishOrderNo(), entity.getTenantId(), entity.getAssetName(), "资产发布审批", "平台管理员", "中", now);
        return toPublishSummary(entity);
    }

    public void updatePublishTemplateBinding(
            String publishOrderNo,
            String policyTemplateId,
            String policyTemplateCode,
            String contractTemplateId,
            String contractTemplateCode) {
        var entity = findPublishOrderEntity(publishOrderNo);
        if (entity == null) {
            return;
        }
        entity.setPolicyTemplateId(policyTemplateId);
        entity.setPolicyTemplateCode(policyTemplateCode);
        entity.setContractTemplateId(contractTemplateId);
        entity.setContractTemplateCode(contractTemplateCode);
        entity.setUpdatedAt(LocalDateTime.now());
        assetPublishOrderMapper.updateById(entity);
    }

    @Transactional
    public ApplicationOrderSummaryVO createApplicationOrder(
            String assetId,
            String assetName,
            String applicant,
            String tenantId,
            String orgId,
            String executionType,
            String subscriptionEndpointId,
            String subscriptionScheduleExpression) {
        var now = LocalDateTime.now();
        var normalizedExecutionType = normalizeExecutionType(executionType);
        var entity = new DataApplicationOrderEntity();
        entity.setApplicationOrderNo(nextBusinessNo("APP"));
        entity.setTenantId(tenantId);
        entity.setOrgId(orgId);
        entity.setAssetId(assetId);
        entity.setAssetName(assetName);
        entity.setApplicant(applicant);
        entity.setApprovalStatus("审批中");
        entity.setExecutionStatus("未执行");
        entity.setExecutionType(normalizedExecutionType);
        entity.setSubscriptionEndpointId(subscriptionEndpointId);
        entity.setSubscriptionScheduleExpression(subscriptionScheduleExpression);
        entity.setTrustStatus("PENDING_TRUST_CHECK");
        entity.setExecutionMessage("SUBSCRIPTION".equals(normalizedExecutionType) ? "等待审批完成后创建订阅任务" : "等待审批完成后发起交换");
        entity.setUpdatedAt(now);
        dataApplicationOrderMapper.insert(entity);

        createWorkflowTask(entity.getApplicationOrderNo(), entity.getTenantId(), entity.getAssetName(), "数据运营审批", "平台管理员", "高", now);
        return toApplicationSummary(entity);
    }

    public long countApplicationsUpdatedOn(LocalDate date, TenantContext context) {
        return dataApplicationOrderMapper.selectCount(Wrappers.<DataApplicationOrderEntity>lambdaQuery()
                .eq(DataScopeSupport.shouldFilterByTenant(context), DataApplicationOrderEntity::getTenantId, context.tenantId())
                .eq(DataScopeSupport.shouldFilterByOrg(context), DataApplicationOrderEntity::getOrgId, context.orgId())
                .eq(DataScopeSupport.shouldFilterBySelf(context), DataApplicationOrderEntity::getApplicant, context.displayName())
                .ge(DataApplicationOrderEntity::getUpdatedAt, date.atStartOfDay())
                .lt(DataApplicationOrderEntity::getUpdatedAt, date.plusDays(1).atStartOfDay()));
    }

    public long countTodoTasksByAssignee(String assignee, TenantContext context) {
        return workflowTaskMapper.selectCount(Wrappers.<WorkflowTaskEntity>lambdaQuery()
                .eq(DataScopeSupport.shouldFilterByTenant(context), WorkflowTaskEntity::getTenantId, context.tenantId())
                .eq(StringUtils.hasText(assignee), WorkflowTaskEntity::getAssignee, assignee));
    }

    public long countSuccessApplications(TenantContext context) {
        return dataApplicationOrderMapper.selectCount(Wrappers.<DataApplicationOrderEntity>lambdaQuery()
                .eq(DataScopeSupport.shouldFilterByTenant(context), DataApplicationOrderEntity::getTenantId, context.tenantId())
                .eq(DataScopeSupport.shouldFilterByOrg(context), DataApplicationOrderEntity::getOrgId, context.orgId())
                .eq(DataScopeSupport.shouldFilterBySelf(context), DataApplicationOrderEntity::getApplicant, context.displayName())
                .eq(DataApplicationOrderEntity::getExecutionStatus, "交换成功"));
    }

    public long countTotalApplications(TenantContext context) {
        return dataApplicationOrderMapper.selectCount(Wrappers.<DataApplicationOrderEntity>lambdaQuery()
                .eq(DataScopeSupport.shouldFilterByTenant(context), DataApplicationOrderEntity::getTenantId, context.tenantId())
                .eq(DataScopeSupport.shouldFilterByOrg(context), DataApplicationOrderEntity::getOrgId, context.orgId())
                .eq(DataScopeSupport.shouldFilterBySelf(context), DataApplicationOrderEntity::getApplicant, context.displayName()));
    }

    public long countPartners(TenantContext context) {
        return partnerOrgInfoMapper.selectCount(Wrappers.<PartnerOrgInfoEntity>lambdaQuery()
                .eq(context != null && "PARTNER".equalsIgnoreCase(context.userType()) && StringUtils.hasText(context.orgId()),
                        PartnerOrgInfoEntity::getPartnerOrgId,
                        context == null ? null : context.orgId()));
    }

    public Map<LocalDate, Long> countApplicationsByDay(LocalDate startDate, TenantContext context) {
        return dataApplicationOrderMapper.selectList(Wrappers.<DataApplicationOrderEntity>lambdaQuery()
                        .eq(DataScopeSupport.shouldFilterByTenant(context), DataApplicationOrderEntity::getTenantId, context.tenantId())
                        .eq(DataScopeSupport.shouldFilterByOrg(context), DataApplicationOrderEntity::getOrgId, context.orgId())
                        .eq(DataScopeSupport.shouldFilterBySelf(context), DataApplicationOrderEntity::getApplicant, context.displayName())
                        .ge(DataApplicationOrderEntity::getUpdatedAt, startDate.atStartOfDay()))
                .stream()
                .collect(Collectors.groupingBy(
                        entity -> entity.getUpdatedAt().toLocalDate(),
                        Collectors.counting()));
    }

    public Map<LocalDate, Long> countApprovedApplicationsByDay(LocalDate startDate, TenantContext context) {
        return dataApplicationOrderMapper.selectList(Wrappers.<DataApplicationOrderEntity>lambdaQuery()
                        .eq(DataScopeSupport.shouldFilterByTenant(context), DataApplicationOrderEntity::getTenantId, context.tenantId())
                        .eq(DataScopeSupport.shouldFilterByOrg(context), DataApplicationOrderEntity::getOrgId, context.orgId())
                        .eq(DataScopeSupport.shouldFilterBySelf(context), DataApplicationOrderEntity::getApplicant, context.displayName())
                        .ge(DataApplicationOrderEntity::getUpdatedAt, startDate.atStartOfDay())
                        .eq(DataApplicationOrderEntity::getApprovalStatus, "已通过"))
                .stream()
                .collect(Collectors.groupingBy(
                        entity -> entity.getUpdatedAt().toLocalDate(),
                        Collectors.counting()));
    }

    public List<WorkflowTaskSummaryVO> listRecentTodoTasks(int limit, String assignee, TenantContext context) {
        return workflowTaskMapper.selectList(Wrappers.<WorkflowTaskEntity>lambdaQuery()
                        .eq(DataScopeSupport.shouldFilterByTenant(context), WorkflowTaskEntity::getTenantId, context.tenantId())
                        .eq(StringUtils.hasText(assignee), WorkflowTaskEntity::getAssignee, assignee)
                        .orderByDesc(WorkflowTaskEntity::getCreatedAt)
                        .last("limit " + limit))
                .stream()
                .map(this::toWorkflowSummary)
                .toList();
    }

    public List<PartnerOrgInfoEntity> listPartnerStatuses(int limit) {
        return partnerOrgInfoMapper.selectList(Wrappers.<PartnerOrgInfoEntity>lambdaQuery()
                .orderByDesc(PartnerOrgInfoEntity::getLastSyncTime)
                .last("limit " + limit));
    }

    public String formatNumber(long value) {
        return String.format("%,d", value);
    }

    private void createWorkflowTask(
            String orderNo,
            String tenantId,
            String assetName,
            String stage,
            String assignee,
            String priority,
            LocalDateTime createdAt) {
        var task = new WorkflowTaskEntity();
        task.setTaskId("TASK-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase(Locale.ROOT));
        task.setTenantId(tenantId);
        task.setOrderNo(orderNo);
        task.setAssetName(assetName);
        task.setStage(stage);
        task.setAssignee(assignee);
        task.setPriority(priority);
        task.setCreatedAt(createdAt);
        workflowTaskMapper.insert(task);
    }

    private AssetPublishSummaryVO toPublishSummary(AssetPublishOrderEntity entity) {
        return new AssetPublishSummaryVO(
                entity.getPublishOrderNo(),
                entity.getDraftId(),
                entity.getAssetId(),
                entity.getAssetName(),
                entity.getSubmitter(),
                entity.getApprovalStatus(),
                entity.getPublishStatus(),
                entity.getPolicyTemplateCode(),
                entity.getContractTemplateCode(),
                entity.getPolicyId(),
                entity.getContractDefinitionIds(),
                formatDateTime(entity.getUpdatedAt()));
    }

    private ApplicationOrderSummaryVO toApplicationSummary(DataApplicationOrderEntity entity) {
        return new ApplicationOrderSummaryVO(
                entity.getApplicationOrderNo(),
                entity.getAssetId(),
                entity.getAssetName(),
                entity.getApplicant(),
                entity.getApprovalStatus(),
                entity.getExecutionStatus(),
                formatDateTime(entity.getUpdatedAt()));
    }

    private WorkflowTaskSummaryVO toWorkflowSummary(WorkflowTaskEntity entity) {
        return new WorkflowTaskSummaryVO(
                entity.getTaskId(),
                entity.getOrderNo(),
                entity.getAssetName(),
                entity.getStage(),
                entity.getAssignee(),
                entity.getPriority(),
                formatDateTime(entity.getCreatedAt()));
    }

    private String normalizeExecutionType(String executionType) {
        if ("SUBSCRIPTION".equalsIgnoreCase(executionType)) {
            return "SUBSCRIPTION";
        }
        return "EXCHANGE";
    }

    private String nextBusinessNo(String prefix) {
        return prefix + "-" + LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE) + "-"
                + UUID.randomUUID().toString().substring(0, 8).toUpperCase(Locale.ROOT);
    }

    private String formatDateTime(LocalDateTime value) {
        return value == null ? "-" : value.format(DISPLAY_TIME_FORMATTER);
    }

}
