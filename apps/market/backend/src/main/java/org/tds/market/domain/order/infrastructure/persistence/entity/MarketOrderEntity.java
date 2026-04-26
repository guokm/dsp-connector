package org.tds.market.domain.order.infrastructure.persistence.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;

@TableName("market_order")
public class MarketOrderEntity {
    @TableId
    private String orderId;
    private String listingId;
    private String assetTitle;
    private String providerOrgId;
    private String providerConnectorId;
    private String consumerSubjectType;
    private String consumerOrgId;
    private String consumerOrgName;
    private String consumerConnectorId;
    private String applicantAccountId;
    private String applicantName;
    private String usagePurpose;
    private String deliveryMode;
    private String approvalStatus;
    private String trustStatus;
    private String exchangeStatus;
    private String billingStatus;
    private String stsGrantId;
    private String orderRequestId;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public String getOrderId() {
        return orderId;
    }

    public void setOrderId(String orderId) {
        this.orderId = orderId;
    }

    public String getListingId() {
        return listingId;
    }

    public void setListingId(String listingId) {
        this.listingId = listingId;
    }

    public String getAssetTitle() {
        return assetTitle;
    }

    public void setAssetTitle(String assetTitle) {
        this.assetTitle = assetTitle;
    }

    public String getProviderOrgId() {
        return providerOrgId;
    }

    public void setProviderOrgId(String providerOrgId) {
        this.providerOrgId = providerOrgId;
    }

    public String getProviderConnectorId() {
        return providerConnectorId;
    }

    public void setProviderConnectorId(String providerConnectorId) {
        this.providerConnectorId = providerConnectorId;
    }

    public String getConsumerSubjectType() {
        return consumerSubjectType;
    }

    public void setConsumerSubjectType(String consumerSubjectType) {
        this.consumerSubjectType = consumerSubjectType;
    }

    public String getConsumerOrgId() {
        return consumerOrgId;
    }

    public void setConsumerOrgId(String consumerOrgId) {
        this.consumerOrgId = consumerOrgId;
    }

    public String getConsumerOrgName() {
        return consumerOrgName;
    }

    public void setConsumerOrgName(String consumerOrgName) {
        this.consumerOrgName = consumerOrgName;
    }

    public String getConsumerConnectorId() {
        return consumerConnectorId;
    }

    public void setConsumerConnectorId(String consumerConnectorId) {
        this.consumerConnectorId = consumerConnectorId;
    }

    public String getApplicantAccountId() {
        return applicantAccountId;
    }

    public void setApplicantAccountId(String applicantAccountId) {
        this.applicantAccountId = applicantAccountId;
    }

    public String getApplicantName() {
        return applicantName;
    }

    public void setApplicantName(String applicantName) {
        this.applicantName = applicantName;
    }

    public String getUsagePurpose() {
        return usagePurpose;
    }

    public void setUsagePurpose(String usagePurpose) {
        this.usagePurpose = usagePurpose;
    }

    public String getDeliveryMode() {
        return deliveryMode;
    }

    public void setDeliveryMode(String deliveryMode) {
        this.deliveryMode = deliveryMode;
    }

    public String getApprovalStatus() {
        return approvalStatus;
    }

    public void setApprovalStatus(String approvalStatus) {
        this.approvalStatus = approvalStatus;
    }

    public String getTrustStatus() {
        return trustStatus;
    }

    public void setTrustStatus(String trustStatus) {
        this.trustStatus = trustStatus;
    }

    public String getExchangeStatus() {
        return exchangeStatus;
    }

    public void setExchangeStatus(String exchangeStatus) {
        this.exchangeStatus = exchangeStatus;
    }

    public String getBillingStatus() {
        return billingStatus;
    }

    public void setBillingStatus(String billingStatus) {
        this.billingStatus = billingStatus;
    }

    public String getStsGrantId() {
        return stsGrantId;
    }

    public void setStsGrantId(String stsGrantId) {
        this.stsGrantId = stsGrantId;
    }

    public String getOrderRequestId() {
        return orderRequestId;
    }

    public void setOrderRequestId(String orderRequestId) {
        this.orderRequestId = orderRequestId;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
}
