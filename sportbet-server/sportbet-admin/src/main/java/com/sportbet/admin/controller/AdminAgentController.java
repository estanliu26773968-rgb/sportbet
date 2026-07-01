package com.sportbet.admin.controller;

import com.sportbet.admin.domain.dto.AdminOrderQueryDTO;
import com.sportbet.admin.domain.vo.AdminAgentReportVO;
import com.sportbet.admin.domain.vo.AdminAgentTeamNodeVO;
import com.sportbet.admin.domain.vo.AdminAgentVO;
import com.sportbet.admin.domain.vo.AdminAgentWithdrawVO;
import com.sportbet.admin.domain.vo.AdminOrderSummaryVO;
import com.sportbet.admin.security.AdminSecurityExpressions;
import com.sportbet.admin.service.AdminService;
import com.sportbet.common.result.PageResult;
import com.sportbet.common.result.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "Admin", description = "平台运营后台")
@RestController
@RequestMapping("/api/admin/agent")
public class AdminAgentController {

    private final AdminService adminService;

    public AdminAgentController(AdminService adminService) {
        this.adminService = adminService;
    }

    @Operation(summary = "代理列表")
    @GetMapping("/list")
    @PreAuthorize(AdminSecurityExpressions.READ)
    public Result<PageResult<AdminAgentVO>> list(AdminOrderQueryDTO query) {
        return Result.success(adminService.listAgents(query));
    }

    @Operation(summary = "代理报表")
    @GetMapping("/report")
    @PreAuthorize(AdminSecurityExpressions.READ)
    public Result<PageResult<AdminAgentReportVO>> report(AdminOrderQueryDTO query) {
        return Result.success(adminService.listAgentReports(query));
    }

    @Operation(summary = "佣金记录")
    @GetMapping("/commission")
    @PreAuthorize(AdminSecurityExpressions.READ)
    public Result<PageResult<AdminOrderSummaryVO>> commission(AdminOrderQueryDTO query) {
        return Result.success(adminService.listAgentCommissions(query));
    }

    @Operation(summary = "代理团队结构")
    @GetMapping("/team")
    @PreAuthorize(AdminSecurityExpressions.READ)
    public Result<List<AdminAgentTeamNodeVO>> team(AdminOrderQueryDTO query) {
        return Result.success(adminService.getAgentTeamTree(query));
    }

    @Operation(summary = "代理提现待审核")
    @GetMapping("/withdraw/pending")
    @PreAuthorize(AdminSecurityExpressions.READ)
    public Result<List<AdminAgentWithdrawVO>> withdrawPending(AdminOrderQueryDTO query) {
        return Result.success(adminService.listAgentWithdrawAudits(query));
    }
}
