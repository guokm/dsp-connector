package org.tds.enterprise.foundation.integration.wallet.application;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.tds.enterprise.domain.audit.application.AuditTrailService;
import org.tds.enterprise.domain.partner.contract.vo.PartnerOrganizationVO;
import org.tds.enterprise.domain.partner.infrastructure.persistence.repository.PartnerRepository;
import org.tds.enterprise.domain.portal.infrastructure.persistence.entity.DataApplicationOrderEntity;
import org.tds.enterprise.domain.portal.infrastructure.persistence.mapper.DataApplicationOrderMapper;
import org.tds.enterprise.domain.trust.contract.vo.IdentityWalletOperationVO;
import org.tds.enterprise.foundation.api.PageResult;
import org.tds.enterprise.foundation.contract.dto.PageQueryDTO;
import org.tds.enterprise.foundation.exception.BusinessException;
import org.tds.enterprise.foundation.exception.UnauthorizedException;
import org.tds.enterprise.foundation.integration.service.TdsWalletIntegrationService;
import org.tds.enterprise.foundation.integration.wallet.contract.dto.SettlementReviewRequestDTO;
import org.tds.enterprise.foundation.integration.wallet.contract.vo.MyWalletVO;
import org.tds.enterprise.foundation.integration.wallet.contract.vo.WalletSettlementRecordVO;
import org.tds.enterprise.foundation.integration.wallet.contract.vo.WalletSettlementSummaryVO;
import org.tds.enterprise.foundation.integration.wallet.persistence.repository.WalletSettlementRepository;
import org.tds.enterprise.foundation.tenant.DataScopeSupport;
import org.tds.enterprise.foundation.tenant.TenantContext;
import org.tds.enterprise.foundation.tenant.TenantContextHolder;

/**
 * 用户侧钱包聚合服务。
 */
@Service
public class MyWalletQueryService {
    private static final int RECENT_RECORD_LIMIT = 200;
    private static final String LOCAL_LEDGER_MESSAGE = "当前余额按本地 wallet_settlement_record 汇总，来源标记为 LOCAL_LEDGER，不等同 wallet-service 实时余额。";

    private final PartnerRepository partnerRepository;
    private final WalletSettlementRepository walletSettlementRepository;
    private final DataApplicationOrderMapper dataApplicationOrderMapper;
    private final TdsWalletIntegrationService tdsWalletIntegrationService;
    private final AuditTrailService auditTrailService;

    public MyWalletQueryService(
            PartnerRepository partnerRepository,
            WalletSettlementRepository walletSettlementRepository,
            DataApplicationOrderMapper dataApplicationOrderMapper,
            TdsWalletIntegrationService tdsWalletIntegrationService,
            AuditTrailService auditTrailService) {
        this.partnerRepository = partnerRepository;
        this.walletSettlementRepository = walletSettlementRepository;
        this.dataApplicationOrderMapper = dataApplicationOrderMapper;
        this.tdsWalletIntegrationService = tdsWalletIntegrationService;
        this.auditTrailService = auditTrailService;
    }

    public MyWalletVO currentWallet() {
        var context = requireAuthenticated();
        if ("PARTNER".equalsIgnoreCase(context.userType())) {
            return partnerWallet(context.orgId());
        }
        return buildInternalWallet(context);
    }

    public PageResult<WalletSettlementRecordVO> currentSettlementList(PageQueryDTO queryDTO) {
        var context = requireAuthenticated();
        if ("PARTNER".equalsIgnoreCase(context.userType())) {
            return walletSettlementRepository.pageByPartnerOrgId(context.orgId(), queryDTO);
        }
        if (DataScopeSupport.isPlatformAdmin(context)) {
            return walletSettlementRepository.page(queryDTO);
        }
        return walletSettlementRepository.pageByBusinessIds(visibleApplicationOrderNos(context), queryDTO);
    }

    public MyWalletVO syncCurrentWallet() {
        var context = requireAuthenticated();
        if ("PARTNER".equalsIgnoreCase(context.userType())) {
            return syncPartnerWallet(context.orgId());
        }
        auditTrailService.recordOperation(
                "MY_WALLET",
                context.userId(),
                "同步我的钱包",
                context.displayName(),
                "SUCCESS",
                "内部用户钱包视图已按本地结算台账刷新");
        return buildInternalWallet(context);
    }

    public IdentityWalletOperationVO recordCurrentWalletExport() {
        var context = requireAuthenticated();
        auditTrailService.recordOperation(
                "MY_WALLET",
                resolveSubjectId(context),
                "导出我的钱包台账",
                context.displayName(),
                "SUCCESS",
                "钱包台账导出动作已审计");
        return operation("WALLET_EXPORT", resolveSubjectId(context), "钱包台账导出动作已记录");
    }

    public IdentityWalletOperationVO requestSettlementReview(SettlementReviewRequestDTO command) {
        var context = requireAuthenticated();
        var settlementRecordId = command == null ? null : command.settlementRecordId();
        if (StringUtils.hasText(settlementRecordId)) {
            var record = walletSettlementRepository.findBySettlementRecordId(settlementRecordId)
                    .orElseThrow(() -> new BusinessException("未找到结算台账"));
            assertCanViewSettlement(context, record);
        }
        auditTrailService.recordOperation(
                "WALLET_SETTLEMENT_REVIEW",
                StringUtils.hasText(settlementRecordId) ? settlementRecordId : resolveSubjectId(context),
                "发起结算复核",
                context.displayName(),
                "SUCCESS",
                StringUtils.hasText(command == null ? null : command.reason()) ? command.reason() : "用户侧发起结算复核");
        auditTrailService.notifyUser(
                "平台管理员",
                "钱包结算复核申请",
                "%s 发起了钱包结算复核。".formatted(context.displayName()));
        return operation("SETTLEMENT_REVIEW_REQUEST", StringUtils.hasText(settlementRecordId) ? settlementRecordId : resolveSubjectId(context), "结算复核申请已提交");
    }

    public MyWalletVO partnerWallet(String partnerOrgId) {
        var context = requireAuthenticated();
        assertCanViewPartnerOrg(context, partnerOrgId);
        var organization = partnerRepository.findOrganizationView(partnerOrgId)
                .orElseThrow(() -> new BusinessException("未找到伙伴机构"));
        var records = walletSettlementRepository.listRecentByPartnerOrgId(partnerOrgId, RECENT_RECORD_LIMIT);
        var summary = walletSettlementRepository.summaryByPartnerOrgId(partnerOrgId);
        return buildWallet("PARTNER_ORG", context, organization, records, summary);
    }

    public MyWalletVO syncPartnerWallet(String partnerOrgId) {
        var context = requireAuthenticated();
        assertCanViewPartnerOrg(context, partnerOrgId);
        var organization = partnerRepository.findOrganization(partnerOrgId)
                .orElseThrow(() -> new BusinessException("未找到伙伴机构"));
        if (!StringUtils.hasText(organization.getDid())) {
            throw new BusinessException("伙伴机构尚未同步 DID，不能创建或同步钱包");
        }
        var result = tdsWalletIntegrationService.ensurePartnerWallet(
                partnerOrgId,
                organization.getName(),
                organization.getDid());
        partnerRepository.updateWalletSyncResult(partnerOrgId, result);
        auditTrailService.recordOperation(
                "PARTNER_WALLET",
                partnerOrgId,
                "同步伙伴钱包",
                context.displayName(),
                "SUCCESS",
                "伙伴机构 %s 钱包状态：%s".formatted(partnerOrgId, result.walletStatus()));
        return partnerWallet(partnerOrgId);
    }

    public MyWalletVO updatePartnerSettlementRatio(String partnerOrgId, Integer settlementRatioBps) {
        var context = requireAuthenticated();
        assertCanViewPartnerOrg(context, partnerOrgId);
        if (settlementRatioBps == null || settlementRatioBps < 0 || settlementRatioBps > 10000) {
            throw new BusinessException("分账比例必须在 0 到 10000 之间");
        }
        partnerRepository.updateSettlementRatio(partnerOrgId, settlementRatioBps);
        auditTrailService.recordOperation(
                "PARTNER_WALLET",
                partnerOrgId,
                "调整伙伴钱包分账比例",
                context.displayName(),
                "SUCCESS",
                "分账比例已调整为 %d bps".formatted(settlementRatioBps));
        return partnerWallet(partnerOrgId);
    }

    public IdentityWalletOperationVO recordPartnerWalletExport(String partnerOrgId) {
        var context = requireAuthenticated();
        assertCanViewPartnerOrg(context, partnerOrgId);
        auditTrailService.recordOperation(
                "PARTNER_WALLET",
                partnerOrgId,
                "导出伙伴钱包台账",
                context.displayName(),
                "SUCCESS",
                "伙伴钱包台账导出动作已审计");
        return operation("PARTNER_WALLET_EXPORT", partnerOrgId, "伙伴钱包台账导出动作已记录");
    }

    private MyWalletVO buildInternalWallet(TenantContext context) {
        var records = DataScopeSupport.isPlatformAdmin(context)
                ? walletSettlementRepository.listRecentAll(RECENT_RECORD_LIMIT)
                : walletSettlementRepository.listRecentByBusinessIds(visibleApplicationOrderNos(context), RECENT_RECORD_LIMIT);
        var summary = DataScopeSupport.isPlatformAdmin(context)
                ? walletSettlementRepository.summary()
                : walletSettlementRepository.summaryByBusinessIds(visibleApplicationOrderNos(context));
        return buildWallet(
                "INTERNAL_USER",
                context,
                null,
                records,
                summary);
    }

    private MyWalletVO buildWallet(
            String subjectType,
            TenantContext context,
            PartnerOrganizationVO organization,
            List<WalletSettlementRecordVO> records,
            WalletSettlementSummaryVO summary) {
        var amounts = summarizeAmounts(records);
        var currency = resolveCurrency(records);
        return new MyWalletVO(
                subjectType,
                context.tenantId(),
                context.orgId(),
                organization == null ? context.orgId() : organization.name(),
                organization == null ? null : organization.partnerOrgId(),
                organization == null ? null : organization.name(),
                organization == null ? null : organization.walletUserId(),
                organization == null ? "LOCAL_LEDGER_VIEW" : organization.walletStatus(),
                organization == null ? null : organization.settlementRatioBps(),
                "LOCAL_LEDGER",
                LOCAL_LEDGER_MESSAGE,
                amounts.settledAmount(),
                summary.totalAmount(),
                amounts.settledAmount(),
                amounts.pendingAmount(),
                amounts.exceptionAmount(),
                currency,
                summary.totalRecords(),
                summary.reconciledRecords(),
                summary.exceptionRecords(),
                summary.statusCounts(),
                records,
                organization == null ? LocalDateTime.now().toString() : organization.lastSyncTime());
    }

    private WalletAmountSummary summarizeAmounts(List<WalletSettlementRecordVO> records) {
        var settled = BigDecimal.ZERO;
        var pending = BigDecimal.ZERO;
        var exception = BigDecimal.ZERO;
        for (var record : records) {
            var amount = record.amount() == null ? BigDecimal.ZERO : record.amount();
            if (isSettled(record.settlementStatus())) {
                settled = settled.add(amount);
            } else if (isException(record)) {
                exception = exception.add(amount);
            } else {
                pending = pending.add(amount);
            }
        }
        return new WalletAmountSummary(settled, pending, exception);
    }

    private boolean isSettled(String status) {
        return "SETTLED".equalsIgnoreCase(status) || "SUCCESS".equalsIgnoreCase(status) || "RECORDED".equalsIgnoreCase(status);
    }

    private boolean isException(WalletSettlementRecordVO record) {
        return "FAILED".equalsIgnoreCase(record.settlementStatus()) || "EXCEPTION".equalsIgnoreCase(record.reconciliationStatus());
    }

    private String resolveCurrency(List<WalletSettlementRecordVO> records) {
        var currencies = records.stream()
                .map(WalletSettlementRecordVO::currency)
                .filter(StringUtils::hasText)
                .distinct()
                .toList();
        if (currencies.isEmpty()) {
            return "POINT";
        }
        return currencies.size() == 1 ? currencies.get(0) : "MIXED";
    }

    private List<String> visibleApplicationOrderNos(TenantContext context) {
        return dataApplicationOrderMapper.selectList(Wrappers.<DataApplicationOrderEntity>lambdaQuery()
                        .eq(DataScopeSupport.shouldFilterByTenant(context), DataApplicationOrderEntity::getTenantId, context.tenantId())
                        .eq(DataScopeSupport.shouldFilterByOrg(context), DataApplicationOrderEntity::getOrgId, context.orgId())
                        .eq(DataScopeSupport.shouldFilterBySelf(context), DataApplicationOrderEntity::getApplicant, context.displayName())
                        .orderByDesc(DataApplicationOrderEntity::getUpdatedAt))
                .stream()
                .map(DataApplicationOrderEntity::getApplicationOrderNo)
                .toList();
    }

    private void assertCanViewSettlement(TenantContext context, WalletSettlementRecordVO record) {
        if ("PARTNER".equalsIgnoreCase(context.userType())) {
            assertCanViewPartnerOrg(context, record.partnerOrgId());
            return;
        }
        if (DataScopeSupport.isPlatformAdmin(context)) {
            return;
        }
        if (!visibleApplicationOrderNos(context).contains(record.businessId())) {
            throw new BusinessException("无权查看其他用户的结算台账");
        }
    }

    private TenantContext requireAuthenticated() {
        var context = TenantContextHolder.getOrDefault();
        if (!context.authenticated()) {
            throw new UnauthorizedException("当前会话已失效，请重新登录");
        }
        return context;
    }

    private void assertCanViewPartnerOrg(TenantContext context, String partnerOrgId) {
        if (!StringUtils.hasText(partnerOrgId)) {
            throw new BusinessException("伙伴机构编号不能为空");
        }
        if ("PARTNER".equalsIgnoreCase(context.userType()) && !partnerOrgId.equals(context.orgId())) {
            throw new BusinessException("无权查看其他伙伴机构的钱包");
        }
    }

    private String resolveSubjectId(TenantContext context) {
        return "PARTNER".equalsIgnoreCase(context.userType()) ? context.orgId() : context.userId();
    }

    private IdentityWalletOperationVO operation(String operationType, String subjectId, String message) {
        return new IdentityWalletOperationVO(
                "op-" + UUID.randomUUID().toString().substring(0, 8),
                operationType,
                subjectId,
                "SUCCESS",
                message,
                LocalDateTime.now().toString());
    }

    private record WalletAmountSummary(
            BigDecimal settledAmount,
            BigDecimal pendingAmount,
            BigDecimal exceptionAmount) {
    }
}
