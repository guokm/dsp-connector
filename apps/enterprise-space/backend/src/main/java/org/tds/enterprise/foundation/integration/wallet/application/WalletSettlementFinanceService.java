package org.tds.enterprise.foundation.integration.wallet.application;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.tds.enterprise.domain.audit.application.AuditTrailService;
import org.tds.enterprise.domain.partner.contract.vo.PartnerOrganizationVO;
import org.tds.enterprise.domain.partner.infrastructure.persistence.repository.PartnerRepository;
import org.tds.enterprise.foundation.api.PageResult;
import org.tds.enterprise.foundation.contract.dto.PageQueryDTO;
import org.tds.enterprise.foundation.exception.BusinessException;
import org.tds.enterprise.foundation.exception.UnauthorizedException;
import org.tds.enterprise.foundation.integration.wallet.contract.dto.SettlementAppealResolveDTO;
import org.tds.enterprise.foundation.integration.wallet.contract.dto.SettlementExportCreateDTO;
import org.tds.enterprise.foundation.integration.wallet.contract.dto.SettlementRuleSaveDTO;
import org.tds.enterprise.foundation.integration.wallet.contract.dto.SettlementStatementGenerateDTO;
import org.tds.enterprise.foundation.integration.wallet.contract.vo.WalletBillingStatementVO;
import org.tds.enterprise.foundation.integration.wallet.contract.vo.WalletSettlementAppealRequestVO;
import org.tds.enterprise.foundation.integration.wallet.contract.vo.WalletSettlementExportRecordVO;
import org.tds.enterprise.foundation.integration.wallet.contract.vo.WalletSettlementRecordVO;
import org.tds.enterprise.foundation.integration.wallet.contract.vo.WalletSettlementRuleVO;
import org.tds.enterprise.foundation.integration.wallet.contract.vo.WalletSubjectViewVO;
import org.tds.enterprise.foundation.integration.wallet.persistence.repository.WalletBillingStatementRepository;
import org.tds.enterprise.foundation.integration.wallet.persistence.repository.WalletSettlementAppealRepository;
import org.tds.enterprise.foundation.integration.wallet.persistence.repository.WalletSettlementExportRecordRepository;
import org.tds.enterprise.foundation.integration.wallet.persistence.repository.WalletSettlementRepository;
import org.tds.enterprise.foundation.integration.wallet.persistence.repository.WalletSettlementRuleRepository;
import org.tds.enterprise.foundation.tenant.TenantContext;
import org.tds.enterprise.foundation.tenant.TenantContextHolder;

/**
 * 钱包结算财务闭环服务。
 */
@Service
public class WalletSettlementFinanceService {
    private static final int MAX_FINANCE_RECORDS = 500;
    private static final String ROLE_PLATFORM_ADMIN = "ROLE_PLATFORM_ADMIN";
    private static final String ROLE_PARTNER_ADMIN = "ROLE_PARTNER_ADMIN";
    private static final String ROLE_GOVERNANCE_MANAGER = "ROLE_GOVERNANCE_MANAGER";
    private static final String ROLE_WALLET_MANAGER = "ROLE_WALLET_MANAGER";
    private static final String ROLE_FINANCE_OPERATOR = "ROLE_FINANCE_OPERATOR";

    private final PartnerRepository partnerRepository;
    private final WalletSettlementRepository walletSettlementRepository;
    private final WalletBillingStatementRepository walletBillingStatementRepository;
    private final WalletSettlementExportRecordRepository walletSettlementExportRecordRepository;
    private final WalletSettlementAppealRepository walletSettlementAppealRepository;
    private final WalletSettlementRuleRepository walletSettlementRuleRepository;
    private final AuditTrailService auditTrailService;

    public WalletSettlementFinanceService(
            PartnerRepository partnerRepository,
            WalletSettlementRepository walletSettlementRepository,
            WalletBillingStatementRepository walletBillingStatementRepository,
            WalletSettlementExportRecordRepository walletSettlementExportRecordRepository,
            WalletSettlementAppealRepository walletSettlementAppealRepository,
            WalletSettlementRuleRepository walletSettlementRuleRepository,
            AuditTrailService auditTrailService) {
        this.partnerRepository = partnerRepository;
        this.walletSettlementRepository = walletSettlementRepository;
        this.walletBillingStatementRepository = walletBillingStatementRepository;
        this.walletSettlementExportRecordRepository = walletSettlementExportRecordRepository;
        this.walletSettlementAppealRepository = walletSettlementAppealRepository;
        this.walletSettlementRuleRepository = walletSettlementRuleRepository;
        this.auditTrailService = auditTrailService;
    }

    public WalletBillingStatementVO generateStatement(SettlementStatementGenerateDTO command) {
        var context = requireAuthenticated();
        requireWalletFinanceRole(context);
        var partnerOrgId = resolvePartnerOrgId(command == null ? null : command.partnerOrgId(), context);
        assertCanManagePartnerOrg(context, partnerOrgId);
        var partner = partnerRepository.findOrganizationView(partnerOrgId)
                .orElseThrow(() -> new BusinessException("未找到伙伴机构"));
        var billPeriod = defaultValue(command == null ? null : command.billPeriod(), LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMM")));
        var currency = defaultValue(command == null ? null : command.currency(), "POINT");
        var billCycle = defaultValue(command == null ? null : command.billCycle(), "MONTHLY");
        var records = walletSettlementRepository.listByFilters(partnerOrgId, billPeriod, currency, MAX_FINANCE_RECORDS);
        var statement = walletBillingStatementRepository.saveGenerated(
                partnerOrgId,
                partner.walletUserId(),
                "PARTNER_ORG",
                billPeriod,
                billCycle,
                currency,
                records,
                context.displayName());
        auditTrailService.recordOperation(
                "WALLET_BILLING_STATEMENT",
                statement.statementId(),
                "生成钱包账单",
                context.displayName(),
                "SUCCESS",
                "伙伴机构 %s，账期 %s，币种 %s，流水 %d 笔".formatted(partnerOrgId, billPeriod, currency, records.size()));
        return statement;
    }

    public PageResult<WalletBillingStatementVO> statementList(PageQueryDTO queryDTO) {
        var context = requireAuthenticated();
        requireWalletFinanceRole(context);
        return walletBillingStatementRepository.page(queryDTO);
    }

    public WalletSettlementExportRecordVO createExport(SettlementExportCreateDTO command) {
        var context = requireAuthenticated();
        requireWalletFinanceRole(context);
        if (command == null || (!StringUtils.hasText(command.statementId()) && !StringUtils.hasText(command.settlementRecordId()))) {
            throw new BusinessException("导出账单或结算台账编号不能为空");
        }
        String partnerOrgId;
        String billPeriod;
        String currency;
        if (StringUtils.hasText(command.statementId())) {
            var statement = walletBillingStatementRepository.findByStatementId(command.statementId())
                    .orElseThrow(() -> new BusinessException("未找到账单"));
            partnerOrgId = statement.partnerOrgId();
            billPeriod = statement.billPeriod();
            currency = statement.currency();
        } else {
            var record = walletSettlementRepository.findBySettlementRecordId(command.settlementRecordId())
                    .orElseThrow(() -> new BusinessException("未找到结算台账"));
            partnerOrgId = record.partnerOrgId();
            billPeriod = record.billPeriod();
            currency = record.currency();
        }
        assertCanManagePartnerOrg(context, partnerOrgId);
        var result = walletSettlementExportRecordRepository.create(
                command.exportType(),
                command.statementId(),
                command.settlementRecordId(),
                partnerOrgId,
                billPeriod,
                currency,
                command.fileFormat(),
                context);
        auditTrailService.recordOperation(
                "WALLET_SETTLEMENT_EXPORT",
                result.exportId(),
                "生成钱包结算导出",
                context.displayName(),
                "SUCCESS",
                "%s 已生成，文件 %s".formatted(result.exportType(), result.fileName()));
        return result;
    }

    public PageResult<WalletSettlementExportRecordVO> exportList(PageQueryDTO queryDTO) {
        var context = requireAuthenticated();
        requireWalletFinanceRole(context);
        return walletSettlementExportRecordRepository.page(queryDTO);
    }

    public PageResult<WalletSettlementAppealRequestVO> appealList(PageQueryDTO queryDTO) {
        var context = requireAuthenticated();
        requireWalletFinanceRole(context);
        return walletSettlementAppealRepository.page(queryDTO);
    }

    public WalletSettlementAppealRequestVO resolveAppeal(SettlementAppealResolveDTO command) {
        var context = requireAuthenticated();
        requireWalletFinanceRole(context);
        var result = walletSettlementAppealRepository.resolve(command, context.displayName());
        auditTrailService.recordOperation(
                "WALLET_SETTLEMENT_APPEAL",
                result.appealRequestId(),
                "处理钱包结算申诉",
                context.displayName(),
                "SUCCESS",
                StringUtils.hasText(command == null ? null : command.appealComment()) ? command.appealComment() : "申诉已处理");
        return result;
    }

    public WalletSettlementRuleVO saveRule(SettlementRuleSaveDTO command) {
        var context = requireAuthenticated();
        requireWalletFinanceRole(context);
        if (command != null && command.settlementRatioBps() != null && (command.settlementRatioBps() < 0 || command.settlementRatioBps() > 10000)) {
            throw new BusinessException("分账比例必须在 0 到 10000 之间");
        }
        if (command != null && StringUtils.hasText(command.partnerOrgId())) {
            assertCanManagePartnerOrg(context, command.partnerOrgId());
        }
        var result = walletSettlementRuleRepository.save(command, context.displayName());
        if (StringUtils.hasText(result.partnerOrgId()) && result.settlementRatioBps() != null) {
            partnerRepository.updateSettlementRatio(result.partnerOrgId(), result.settlementRatioBps());
        }
        auditTrailService.recordOperation(
                "WALLET_SETTLEMENT_RULE",
                result.ruleId(),
                "保存钱包结算规则",
                context.displayName(),
                "SUCCESS",
                "主体 %s，币种 %s，账期 %s，分账 %d bps".formatted(
                        defaultValue(result.partnerOrgId(), "GLOBAL"),
                        result.currency(),
                        result.billCycle(),
                        result.settlementRatioBps()));
        return result;
    }

    public PageResult<WalletSettlementRuleVO> ruleList(PageQueryDTO queryDTO) {
        var context = requireAuthenticated();
        requireWalletFinanceRole(context);
        return walletSettlementRuleRepository.page(queryDTO);
    }

    public List<WalletSubjectViewVO> subjectWalletViews(PageQueryDTO queryDTO) {
        var context = requireAuthenticated();
        requireWalletFinanceRole(context);
        var keyword = queryDTO == null ? null : queryDTO.keyword();
        var records = "PARTNER".equalsIgnoreCase(context.userType())
                ? walletSettlementRepository.listByFilters(context.orgId(), null, null, MAX_FINANCE_RECORDS)
                : walletSettlementRepository.listRecentAll(MAX_FINANCE_RECORDS);
        var views = new ArrayList<WalletSubjectViewVO>();
        var partnerRows = "PARTNER".equalsIgnoreCase(context.userType())
                ? partnerRepository.findOrganizationView(context.orgId()).map(List::of).orElseGet(List::of)
                : partnerRepository.pageOrganizations(new PageQueryDTO(1, 200, null, null)).records();
        for (var partner : partnerRows) {
            var partnerRecords = records.stream()
                    .filter(record -> partner.partnerOrgId().equals(record.partnerOrgId()))
                    .toList();
            views.add(buildSubjectView(
                    partner.partnerOrgId(),
                    "PARTNER_ORG",
                    partner.name(),
                    partner.partnerOrgId(),
                    partner.walletUserId(),
                    defaultValue(partner.walletStatus(), "UNKNOWN"),
                    partnerRecords,
                    "WALLET_SERVICE",
                    partner.lastSyncTime()));
        }
        views.add(buildSubjectView(
                context.userId(),
                "USER",
                context.displayName(),
                "PARTNER".equalsIgnoreCase(context.userType()) ? context.orgId() : context.orgId(),
                null,
                "LOCAL_LEDGER_VIEW",
                records,
                "LOCAL_LEDGER",
                LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"))));
        var applicationGroups = new LinkedHashMap<String, List<WalletSettlementRecordVO>>();
        records.stream()
                .sorted(Comparator.comparing(WalletSettlementRecordVO::updatedAt, Comparator.nullsLast(String::compareTo)).reversed())
                .forEach(record -> applicationGroups.computeIfAbsent(record.businessId(), key -> new ArrayList<>()).add(record));
        applicationGroups.entrySet().stream()
                .limit(100)
                .forEach(entry -> views.add(buildSubjectView(
                        entry.getKey(),
                        "APPLICATION",
                        entry.getKey(),
                        entry.getValue().isEmpty() ? null : entry.getValue().get(0).partnerOrgId(),
                        entry.getValue().isEmpty() ? null : entry.getValue().get(0).walletUserId(),
                        "BUSINESS_LEDGER",
                        entry.getValue(),
                        "LOCAL_LEDGER",
                        entry.getValue().isEmpty() ? "-" : entry.getValue().get(0).updatedAt())));
        if (!StringUtils.hasText(keyword)) {
            return views;
        }
        var normalizedKeyword = keyword.toLowerCase();
        return views.stream()
                .filter(view -> (view.subjectId() + " " + view.subjectType() + " " + view.subjectName() + " " + view.partnerOrgId() + " " + view.walletUserId())
                        .toLowerCase()
                        .contains(normalizedKeyword))
                .toList();
    }

    private WalletSubjectViewVO buildSubjectView(
            String subjectId,
            String subjectType,
            String subjectName,
            String partnerOrgId,
            String walletUserId,
            String walletStatus,
            List<WalletSettlementRecordVO> records,
            String ledgerSource,
            String lastSyncTime) {
        var total = BigDecimal.ZERO;
        var pending = BigDecimal.ZERO;
        var exception = BigDecimal.ZERO;
        var currency = "POINT";
        for (var record : records) {
            var amount = record.amount() == null ? BigDecimal.ZERO : record.amount();
            if (!StringUtils.hasText(currency) || "POINT".equals(currency)) {
                currency = defaultValue(record.currency(), currency);
            } else if (StringUtils.hasText(record.currency()) && !currency.equals(record.currency())) {
                currency = "MIXED";
            }
            if (isSettled(record.settlementStatus())) {
                total = total.add(amount);
            } else if ("FAILED".equalsIgnoreCase(record.settlementStatus()) || "EXCEPTION".equalsIgnoreCase(record.reconciliationStatus())) {
                exception = exception.add(amount);
            } else {
                pending = pending.add(amount);
            }
        }
        return new WalletSubjectViewVO(
                subjectId,
                subjectType,
                subjectName,
                partnerOrgId,
                walletUserId,
                walletStatus,
                currency,
                total,
                pending,
                exception,
                records.size(),
                ledgerSource,
                lastSyncTime);
    }

    private String resolvePartnerOrgId(String requestedPartnerOrgId, TenantContext context) {
        if (StringUtils.hasText(requestedPartnerOrgId)) {
            return requestedPartnerOrgId;
        }
        if ("PARTNER".equalsIgnoreCase(context.userType())) {
            return context.orgId();
        }
        throw new BusinessException("伙伴机构编号不能为空");
    }

    private void assertCanManagePartnerOrg(TenantContext context, String partnerOrgId) {
        if ("PARTNER".equalsIgnoreCase(context.userType()) && !context.orgId().equals(partnerOrgId)) {
            throw new BusinessException("无权处理其他伙伴机构的钱包结算");
        }
    }

    private TenantContext requireAuthenticated() {
        var context = TenantContextHolder.getOrDefault();
        if (!context.authenticated()) {
            throw new UnauthorizedException("当前会话已失效，请重新登录");
        }
        return context;
    }

    private void requireWalletFinanceRole(TenantContext context) {
        if (!hasAnyRole(
                context.roleCodes(),
                ROLE_PLATFORM_ADMIN,
                ROLE_PARTNER_ADMIN,
                ROLE_GOVERNANCE_MANAGER,
                ROLE_WALLET_MANAGER,
                ROLE_FINANCE_OPERATOR)) {
            throw new UnauthorizedException("暂无钱包结算财务权限");
        }
    }

    private boolean hasAnyRole(List<String> roleCodes, String... expectedRoles) {
        if (roleCodes == null || roleCodes.isEmpty()) {
            return false;
        }
        for (var expectedRole : expectedRoles) {
            if (roleCodes.contains(expectedRole)) {
                return true;
            }
        }
        return false;
    }

    private boolean isSettled(String status) {
        return "SETTLED".equalsIgnoreCase(status) || "SUCCESS".equalsIgnoreCase(status) || "RECORDED".equalsIgnoreCase(status);
    }

    private String defaultValue(String value, String defaultValue) {
        return StringUtils.hasText(value) ? value : defaultValue;
    }
}
