package org.tds.enterprise.domain.workspace.contract.vo;

import java.util.List;

/**
 * 首页工作台响应对象。
 */
public record WorkspaceDashboardVO(
        String greeting,
        List<MetricCardVO> metricCards,
        List<TrendItemVO> trendItems,
        List<ThemeDistributionVO> themeDistributions,
        List<TodoItemVO> todoItems,
        List<HotAssetVO> hotAssets,
        List<PartnerStatusVO> partnerStatuses,
        List<PlatformSummaryVO> platformSummaries) {

    /**
     * 工作台 KPI 卡片。
     */
    public record MetricCardVO(String title, String value, String delta, String tone) {
    }

    /**
     * 趋势图数据点。
     */
    public record TrendItemVO(String day, String type, Integer value) {
    }

    /**
     * 主题域分布。
     */
    public record ThemeDistributionVO(String type, Integer value) {
    }

    /**
     * 待办列表项。
     */
    public record TodoItemVO(String key, String orderNo, String assetName, String stage, String applicant, String priority) {
    }

    /**
     * 热门资产列表项。
     */
    public record HotAssetVO(String key, String assetName, String provider, String status, String heat) {
    }

    /**
     * 伙伴状态列表项。
     */
    public record PartnerStatusVO(String name, String status, String color) {
    }

    /**
     * 平台摘要卡片。
     */
    public record PlatformSummaryVO(String title, String value, String description) {
    }
}
