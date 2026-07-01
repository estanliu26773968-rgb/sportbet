package com.sportbet.dashboard.controller;

import com.sportbet.common.result.Result;
import com.sportbet.dashboard.domain.dto.DashboardQueryDTO;
import com.sportbet.dashboard.domain.vo.DashboardCockpitVO;
import com.sportbet.dashboard.security.DashboardSecurityExpressions;
import com.sportbet.dashboard.service.DashboardService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "AdminAnalytics", description = "数据驾驶舱")
@RestController
@RequestMapping("/api/admin/analytics")
public class AdminAnalyticsController {

    private final DashboardService dashboardService;

    public AdminAnalyticsController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @Operation(summary = "数据驾驶舱全量数据")
    @GetMapping("/cockpit")
    @PreAuthorize(DashboardSecurityExpressions.READ)
    public Result<DashboardCockpitVO> cockpit(DashboardQueryDTO query) {
        if (query == null) query = new DashboardQueryDTO();
        return Result.success(dashboardService.getCockpit(query));
    }
}
