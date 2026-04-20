package org.tds.enterprise.domain.portal.infrastructure.persistence.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDate;
import java.time.LocalDateTime;
import lombok.Data;

/**
 * 数据申请单实体。
 */
@Data
@TableName("data_application_order")
public class DataApplicationOrderEntity {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String applicationOrderNo;
    private String tenantId;
    private String orgId;
    private String assetId;
    private String assetName;
    private String applicant;
    private String approvalStatus;
    private String executionStatus;
    private String executionType;
    private String negotiationId;
    private String contractId;
    private String transferId;
    private String subscriptionTaskId;
    private String subscriptionEndpointId;
    private String subscriptionScheduleExpression;
    private String settlementId;
    private String rewardStatus;
    private String approvalTicket;
    private LocalDate useStartDate;
    private LocalDate useEndDate;
    private String dataScope;
    private String executionMessage;
    private String trustedCredentialId;
    private String stsGrantId;
    private String trustStatus;
    private LocalDateTime updatedAt;
}
