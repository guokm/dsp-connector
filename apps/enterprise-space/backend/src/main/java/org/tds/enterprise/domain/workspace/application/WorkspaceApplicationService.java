package org.tds.enterprise.domain.workspace.application;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.tds.enterprise.domain.catalog.infrastructure.persistence.repository.CatalogRepository;
import org.tds.enterprise.domain.portal.infrastructure.persistence.repository.PortalRepository;
import org.tds.enterprise.domain.workspace.contract.vo.WorkspaceDashboardVO;
import org.tds.enterprise.foundation.exception.UnauthorizedException;
import org.tds.enterprise.foundation.integration.log.persistence.repository.IntegrationAuditLogRepository;
import org.tds.enterprise.foundation.tenant.TenantContextHolder;

/**
 * 首页工作台应用服务。
 */
@Service
public class WorkspaceApplicationService {
    private static final DateTimeFormatter SHORT_DAY_FORMATTER = DateTimeFormatter.ofPattern("MM-dd");

    private final PortalRepository portalRepository;
    private final CatalogRepository catalogRepository;
    private final IntegrationAuditLogRepository integrationAuditLogRepository;

    public WorkspaceApplicationService(
            PortalRepository portalRepository,
            CatalogRepository catalogRepository,
            IntegrationAuditLogRepository integrationAuditLogRepository) {
        this.portalRepository = portalRepository;
        this.catalogRepository = catalogRepository;
        this.integrationAuditLogRepository = integrationAuditLogRepository;
    }

    public WorkspaceDashboardVO getDashboard() {
        var context = TenantContextHolder.getOrDefault();
        if (!context.authenticated()) {
            throw new UnauthorizedException("请先登录后再访问首页工作台");
        }
        var today = LocalDate.now();
        var todayApplicationCount = portalRepository.countApplicationsUpdatedOn(today, context);
        var todoCount = portalRepository.countTodoTasksByAssignee(context.displayName(), context);
        var successCount = portalRepository.countSuccessApplications(context);
        var totalApplicationCount = portalRepository.countTotalApplications(context);
        var partnerCount = portalRepository.countPartners(context);

        return new WorkspaceDashboardVO(
                "欢迎回来，%s。当前租户的申请、审批与交换状态已经为你准备好。".formatted(context.displayName()),
                List.of(
                        new WorkspaceDashboardVO.MetricCardVO("今日申请数", portalRepository.formatNumber(todayApplicationCount), "来自 MySQL 实时统计", "#1677FF"),
                        new WorkspaceDashboardVO.MetricCardVO("待我审批", portalRepository.formatNumber(todoCount), "按当前登录人聚合", "#FAAD14"),
                        new WorkspaceDashboardVO.MetricCardVO("成功交换", portalRepository.formatNumber(successCount), "成功率 %s".formatted(calculateSuccessRate(successCount, totalApplicationCount)), "#52C41A"),
                        new WorkspaceDashboardVO.MetricCardVO("活跃伙伴", portalRepository.formatNumber(partnerCount), "已接入伙伴机构总数", "#0958D9")),
                buildTrendItems(today),
                buildThemeDistributions(),
                portalRepository.listRecentTodoTasks(5, context.displayName(), context).stream()
                        .map(item -> new WorkspaceDashboardVO.TodoItemVO(item.taskId(), item.orderNo(), item.assetName(), item.stage(), item.assignee(), item.priority()))
                        .toList(),
                catalogRepository.listTopHotAssets(3).stream()
                        .map(entity -> new WorkspaceDashboardVO.HotAssetVO(
                                entity.getAssetId(),
                                entity.getAssetName(),
                                entity.getProviderName(),
                                entity.getStatus(),
                                portalRepository.formatNumber(entity.getHeat() == null ? 0 : entity.getHeat())))
                        .toList(),
                portalRepository.listPartnerStatuses(3).stream()
                        .map(entity -> new WorkspaceDashboardVO.PartnerStatusVO(entity.getName(), entity.getStatus(), entity.getColor()))
                        .toList(),
                List.of(
                        new WorkspaceDashboardVO.PlatformSummaryVO(
                                "目录同步",
                                catalogRepository.findLatestSyncTime().map(value -> value.format(DateTimeFormatter.ofPattern("HH:mm"))).orElse("--"),
                                "目录缓存最近一次更新时间"),
                        new WorkspaceDashboardVO.PlatformSummaryVO(
                                "交换成功率",
                                calculateSuccessRate(successCount, totalApplicationCount),
                                "按申请单执行状态实时计算"),
                        new WorkspaceDashboardVO.PlatformSummaryVO(
                                "回调重试",
                                portalRepository.formatNumber(integrationAuditLogRepository.countFailedRecords()),
                                "来自集成审计失败记录")));
    }

    private List<WorkspaceDashboardVO.TrendItemVO> buildTrendItems(LocalDate today) {
        var startDate = today.minusDays(6);
        var context = TenantContextHolder.getOrDefault();
        var requestTrend = portalRepository.countApplicationsByDay(startDate, context);
        var approvedTrend = portalRepository.countApprovedApplicationsByDay(startDate, context);
        var items = new ArrayList<WorkspaceDashboardVO.TrendItemVO>();
        for (int offset = 0; offset < 7; offset++) {
            var day = startDate.plusDays(offset);
            items.add(new WorkspaceDashboardVO.TrendItemVO(
                    day.format(SHORT_DAY_FORMATTER),
                    "申请单",
                    requestTrend.getOrDefault(day, 0L).intValue()));
            items.add(new WorkspaceDashboardVO.TrendItemVO(
                    day.format(SHORT_DAY_FORMATTER),
                    "审批完成",
                    approvedTrend.getOrDefault(day, 0L).intValue()));
        }
        return items;
    }

    private List<WorkspaceDashboardVO.ThemeDistributionVO> buildThemeDistributions() {
        return catalogRepository.countByThemeDomain().entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue(Comparator.reverseOrder()))
                .map(entry -> new WorkspaceDashboardVO.ThemeDistributionVO(entry.getKey(), entry.getValue().intValue()))
                .toList();
    }

    private String calculateSuccessRate(long successCount, long totalCount) {
        if (totalCount <= 0) {
            return "0%";
        }
        var rate = successCount * 100.0 / totalCount;
        return "%.1f%%".formatted(rate);
    }
}
