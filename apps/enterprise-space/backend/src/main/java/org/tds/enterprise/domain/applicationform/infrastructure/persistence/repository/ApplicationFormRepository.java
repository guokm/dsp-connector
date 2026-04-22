package org.tds.enterprise.domain.applicationform.infrastructure.persistence.repository;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Repository;
import org.springframework.util.StringUtils;
import org.tds.enterprise.domain.applicationform.contract.dto.ApplicationAttachmentSaveDTO;
import org.tds.enterprise.domain.applicationform.contract.dto.ApplicationItemSaveDTO;
import org.tds.enterprise.domain.applicationform.contract.vo.ApplicationAttachmentVO;
import org.tds.enterprise.domain.applicationform.contract.vo.ApplicationExecutionRecordVO;
import org.tds.enterprise.domain.applicationform.contract.vo.ApplicationItemVO;
import org.tds.enterprise.domain.applicationform.infrastructure.persistence.entity.ApplicationAttachmentEntity;
import org.tds.enterprise.domain.applicationform.infrastructure.persistence.entity.ApplicationExecutionRecordEntity;
import org.tds.enterprise.domain.applicationform.infrastructure.persistence.entity.DataApplicationItemEntity;
import org.tds.enterprise.domain.applicationform.infrastructure.persistence.mapper.ApplicationAttachmentMapper;
import org.tds.enterprise.domain.applicationform.infrastructure.persistence.mapper.ApplicationExecutionRecordMapper;
import org.tds.enterprise.domain.applicationform.infrastructure.persistence.mapper.DataApplicationItemMapper;
import org.tds.enterprise.domain.portal.infrastructure.persistence.entity.DataApplicationOrderEntity;
import org.tds.enterprise.domain.portal.infrastructure.persistence.mapper.DataApplicationOrderMapper;
import org.tds.enterprise.domain.subscription.contract.vo.UsageRecordVO;
import org.tds.enterprise.foundation.tenant.DataScopeSupport;
import org.tds.enterprise.foundation.tenant.TenantContext;

/**
 * 数据申请域仓储。
 */
@Repository
public class ApplicationFormRepository {
    private static final DateTimeFormatter DISPLAY_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final DataApplicationItemMapper dataApplicationItemMapper;
    private final ApplicationAttachmentMapper applicationAttachmentMapper;
    private final ApplicationExecutionRecordMapper applicationExecutionRecordMapper;
    private final DataApplicationOrderMapper dataApplicationOrderMapper;

    public ApplicationFormRepository(
            DataApplicationItemMapper dataApplicationItemMapper,
            ApplicationAttachmentMapper applicationAttachmentMapper,
            ApplicationExecutionRecordMapper applicationExecutionRecordMapper,
            DataApplicationOrderMapper dataApplicationOrderMapper) {
        this.dataApplicationItemMapper = dataApplicationItemMapper;
        this.applicationAttachmentMapper = applicationAttachmentMapper;
        this.applicationExecutionRecordMapper = applicationExecutionRecordMapper;
        this.dataApplicationOrderMapper = dataApplicationOrderMapper;
    }

    public void createDefaultItem(String applicationOrderNo, String assetName) {
        var entity = new DataApplicationItemEntity();
        entity.setItemId("item-" + UUID.randomUUID().toString().substring(0, 8));
        entity.setApplicationOrderNo(applicationOrderNo);
        entity.setAssetName(assetName);
        entity.setPurpose("通用业务分析");
        entity.setUseDuration("30天");
        entity.setTargetSystem("企业协同空间");
        entity.setApprovalTicket("TICKET-" + applicationOrderNo.replace("APP-", ""));
        entity.setDataScope(assetName + " 核心分析字段");
        dataApplicationItemMapper.insert(entity);
    }

    public ApplicationExecutionRecordEntity saveExecutionRecord(String applicationOrderNo, String executionType, String status, String summary, String errorMessage) {
        var entity = new ApplicationExecutionRecordEntity();
        entity.setExecutionId("exec-" + UUID.randomUUID().toString().substring(0, 8));
        entity.setApplicationOrderNo(applicationOrderNo);
        entity.setExecutionType(executionType);
        entity.setStatus(status);
        entity.setReceiptSummary(summary);
        entity.setErrorMessage(errorMessage);
        entity.setLastSyncAt(LocalDateTime.now());
        entity.setUpdatedAt(LocalDateTime.now());
        applicationExecutionRecordMapper.insert(entity);
        return entity;
    }

    public void updateExecutionRecord(String applicationOrderNo, String status, String summary, String errorMessage) {
        updateExecutionRecord(applicationOrderNo, null, status, summary, errorMessage);
    }

    public void updateExecutionRecord(String applicationOrderNo, String executionType, String status, String summary, String errorMessage) {
        var entity = applicationExecutionRecordMapper.selectOne(Wrappers.<ApplicationExecutionRecordEntity>lambdaQuery()
                .eq(ApplicationExecutionRecordEntity::getApplicationOrderNo, applicationOrderNo)
                .orderByDesc(ApplicationExecutionRecordEntity::getUpdatedAt)
                .last("limit 1"));
        if (entity == null) {
            saveExecutionRecord(applicationOrderNo, StringUtils.hasText(executionType) ? executionType : "EXCHANGE", status, summary, errorMessage);
            return;
        }
        if (StringUtils.hasText(executionType)) {
            entity.setExecutionType(executionType);
        }
        entity.setStatus(status);
        entity.setReceiptSummary(summary);
        entity.setErrorMessage(errorMessage);
        entity.setLastSyncAt(LocalDateTime.now());
        entity.setUpdatedAt(LocalDateTime.now());
        applicationExecutionRecordMapper.updateById(entity);
    }

    public List<ApplicationItemVO> listItems(String applicationOrderNo) {
        return dataApplicationItemMapper.selectList(Wrappers.<DataApplicationItemEntity>lambdaQuery()
                        .eq(DataApplicationItemEntity::getApplicationOrderNo, applicationOrderNo))
                .stream()
                .map(item -> new ApplicationItemVO(
                        item.getItemId(),
                        item.getApplicationOrderNo(),
                        item.getAssetName(),
                        item.getPurpose(),
                        item.getUseDuration(),
                        item.getTargetSystem(),
                        item.getApprovalTicket(),
                        item.getDataScope(),
                        formatDate(item.getUseStartDate()),
                        formatDate(item.getUseEndDate())))
                .toList();
    }

    public ApplicationItemVO saveItem(ApplicationItemSaveDTO command) {
        var entity = new DataApplicationItemEntity();
        entity.setItemId("item-" + UUID.randomUUID().toString().substring(0, 8));
        entity.setApplicationOrderNo(command.applicationOrderNo());
        entity.setAssetName(command.assetName());
        entity.setPurpose(command.purpose());
        entity.setUseDuration(command.useDuration());
        entity.setTargetSystem(command.targetSystem());
        entity.setApprovalTicket(command.approvalTicket());
        entity.setDataScope(command.dataScope());
        entity.setUseStartDate(command.useStartDate());
        entity.setUseEndDate(command.useEndDate());
        dataApplicationItemMapper.insert(entity);
        syncOrderFields(command);
        return new ApplicationItemVO(
                entity.getItemId(),
                entity.getApplicationOrderNo(),
                entity.getAssetName(),
                entity.getPurpose(),
                entity.getUseDuration(),
                entity.getTargetSystem(),
                entity.getApprovalTicket(),
                entity.getDataScope(),
                formatDate(entity.getUseStartDate()),
                formatDate(entity.getUseEndDate()));
    }

    public ApplicationItemVO updateItem(ApplicationItemSaveDTO command) {
        var entity = dataApplicationItemMapper.selectOne(Wrappers.<DataApplicationItemEntity>lambdaQuery()
                .eq(DataApplicationItemEntity::getItemId, command.itemId())
                .last("limit 1"));
        if (entity == null) {
            return saveItem(command);
        }
        entity.setAssetName(command.assetName());
        entity.setPurpose(command.purpose());
        entity.setUseDuration(command.useDuration());
        entity.setTargetSystem(command.targetSystem());
        entity.setApprovalTicket(command.approvalTicket());
        entity.setDataScope(command.dataScope());
        entity.setUseStartDate(command.useStartDate());
        entity.setUseEndDate(command.useEndDate());
        dataApplicationItemMapper.updateById(entity);
        syncOrderFields(command);
        return new ApplicationItemVO(
                entity.getItemId(),
                entity.getApplicationOrderNo(),
                entity.getAssetName(),
                entity.getPurpose(),
                entity.getUseDuration(),
                entity.getTargetSystem(),
                entity.getApprovalTicket(),
                entity.getDataScope(),
                formatDate(entity.getUseStartDate()),
                formatDate(entity.getUseEndDate()));
    }

    public void deleteItem(String itemId) {
        dataApplicationItemMapper.delete(Wrappers.<DataApplicationItemEntity>lambdaQuery()
                .eq(DataApplicationItemEntity::getItemId, itemId));
    }

    public List<ApplicationAttachmentVO> listAttachments(String applicationOrderNo) {
        return applicationAttachmentMapper.selectList(Wrappers.<ApplicationAttachmentEntity>lambdaQuery()
                        .eq(ApplicationAttachmentEntity::getApplicationOrderNo, applicationOrderNo)
                        .orderByDesc(ApplicationAttachmentEntity::getCreatedAt))
                .stream()
                .map(item -> new ApplicationAttachmentVO(
                        item.getAttachmentId(),
                        item.getApplicationOrderNo(),
                        item.getFileName(),
                        item.getFileUrl(),
                        item.getUploadedBy(),
                        item.getCreatedAt() == null ? "-" : item.getCreatedAt().format(DISPLAY_TIME_FORMATTER)))
                .toList();
    }

    public ApplicationAttachmentVO saveAttachment(ApplicationAttachmentSaveDTO command, String uploadedBy) {
        var entity = new ApplicationAttachmentEntity();
        entity.setAttachmentId("att-" + UUID.randomUUID().toString().substring(0, 8));
        entity.setApplicationOrderNo(command.applicationOrderNo());
        entity.setFileName(command.fileName());
        entity.setFileUrl(command.fileUrl());
        entity.setUploadedBy(uploadedBy);
        entity.setCreatedAt(LocalDateTime.now());
        applicationAttachmentMapper.insert(entity);
        return new ApplicationAttachmentVO(entity.getAttachmentId(), entity.getApplicationOrderNo(), entity.getFileName(), entity.getFileUrl(), entity.getUploadedBy(), entity.getCreatedAt().format(DISPLAY_TIME_FORMATTER));
    }

    public ApplicationAttachmentVO updateAttachment(ApplicationAttachmentSaveDTO command, String uploadedBy) {
        var entity = applicationAttachmentMapper.selectOne(Wrappers.<ApplicationAttachmentEntity>lambdaQuery()
                .eq(ApplicationAttachmentEntity::getAttachmentId, command.attachmentId())
                .last("limit 1"));
        if (entity == null) {
            return saveAttachment(command, uploadedBy);
        }
        entity.setFileName(command.fileName());
        entity.setFileUrl(command.fileUrl());
        entity.setUploadedBy(uploadedBy);
        entity.setCreatedAt(LocalDateTime.now());
        applicationAttachmentMapper.updateById(entity);
        return new ApplicationAttachmentVO(entity.getAttachmentId(), entity.getApplicationOrderNo(), entity.getFileName(), entity.getFileUrl(), entity.getUploadedBy(), entity.getCreatedAt().format(DISPLAY_TIME_FORMATTER));
    }

    public void deleteAttachment(String attachmentId) {
        applicationAttachmentMapper.delete(Wrappers.<ApplicationAttachmentEntity>lambdaQuery()
                .eq(ApplicationAttachmentEntity::getAttachmentId, attachmentId));
    }

    public List<ApplicationExecutionRecordVO> listExecutions(String applicationOrderNo) {
        return applicationExecutionRecordMapper.selectList(Wrappers.<ApplicationExecutionRecordEntity>lambdaQuery()
                        .eq(ApplicationExecutionRecordEntity::getApplicationOrderNo, applicationOrderNo)
                        .orderByDesc(ApplicationExecutionRecordEntity::getUpdatedAt))
                .stream()
                .map(item -> new ApplicationExecutionRecordVO(
                        item.getExecutionId(),
                        item.getApplicationOrderNo(),
                        item.getExecutionType(),
                        item.getStatus(),
                        item.getReceiptSummary(),
                        item.getErrorMessage(),
                        item.getLastSyncAt() == null ? "-" : item.getLastSyncAt().format(DISPLAY_TIME_FORMATTER),
                        item.getUpdatedAt() == null ? "-" : item.getUpdatedAt().format(DISPLAY_TIME_FORMATTER)))
                .toList();
    }

    public List<UsageRecordVO> listUsageRecords(TenantContext context) {
        var applicationExecutions = applicationExecutionRecordMapper.selectList(Wrappers.<ApplicationExecutionRecordEntity>lambdaQuery()
                .orderByDesc(ApplicationExecutionRecordEntity::getUpdatedAt));
        return applicationExecutions.stream().map(record -> {
            var order = dataApplicationOrderMapper.selectOne(Wrappers.<DataApplicationOrderEntity>lambdaQuery()
                    .eq(DataApplicationOrderEntity::getApplicationOrderNo, record.getApplicationOrderNo())
                    .last("limit 1"));
            if (order == null) {
                return null;
            }
            if (DataScopeSupport.shouldFilterByTenant(context) && !context.tenantId().equals(order.getTenantId())) {
                return null;
            }
            if (DataScopeSupport.shouldFilterByOrg(context) && !context.orgId().equals(order.getOrgId())) {
                return null;
            }
            if (DataScopeSupport.shouldFilterBySelf(context) && !context.displayName().equals(order.getApplicant())) {
                return null;
            }
            return new UsageRecordVO(
                    record.getExecutionId(),
                    "APPLICATION",
                    record.getApplicationOrderNo(),
                    order.getAssetName(),
                    record.getStatus(),
                    record.getReceiptSummary(),
                    record.getUpdatedAt() == null ? "-" : record.getUpdatedAt().format(DISPLAY_TIME_FORMATTER));
        }).filter(java.util.Objects::nonNull).toList();
    }

    private String formatDate(java.time.LocalDate value) {
        return value == null ? "-" : value.toString();
    }

    /**
     * 申请项上的审批单号、时间范围和范围说明会同步回主申请单，便于详情页聚合展示。
     */
    private void syncOrderFields(ApplicationItemSaveDTO command) {
        var order = dataApplicationOrderMapper.selectOne(Wrappers.<DataApplicationOrderEntity>lambdaQuery()
                .eq(DataApplicationOrderEntity::getApplicationOrderNo, command.applicationOrderNo())
                .last("limit 1"));
        if (order == null) {
            return;
        }
        order.setApprovalTicket(command.approvalTicket());
        order.setUseStartDate(command.useStartDate());
        order.setUseEndDate(command.useEndDate());
        order.setDataScope(command.dataScope());
        dataApplicationOrderMapper.updateById(order);
    }
}
