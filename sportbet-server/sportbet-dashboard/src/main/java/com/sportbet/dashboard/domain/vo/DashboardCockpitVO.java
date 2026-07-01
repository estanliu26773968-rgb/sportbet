package com.sportbet.dashboard.domain.vo;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
public class DashboardCockpitVO {
    private LocalDateTime snapshotTime;
    private DashboardKpiVO kpi;
    private List<DashboardProductVO> products;
    private DashboardFinancialFlowVO financialFlow;
    private DashboardAgentVO agent;
    private DashboardVipVO vip;
    private DashboardRiskVO risk;
    private DashboardTrendVO trend7d;
    private DashboardTrendVO trend30d;
    private List<DashboardFeedItemVO> realtimeFeed;
}
