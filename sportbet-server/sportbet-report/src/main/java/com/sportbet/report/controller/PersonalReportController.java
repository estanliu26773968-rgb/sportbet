package com.sportbet.report.controller;

import com.sportbet.agent.domain.dto.CommissionQueryDTO;
import com.sportbet.agent.domain.vo.CommissionVO;
import com.sportbet.agent.service.AgentService;
import com.sportbet.common.result.PageResult;
import com.sportbet.common.result.Result;
import com.sportbet.report.domain.dto.PersonalReportQueryDTO;
import com.sportbet.report.domain.vo.ActiveMemberReportSummaryVO;
import com.sportbet.report.domain.vo.ActiveMemberReportVO;
import com.sportbet.report.domain.vo.RebateReportSummaryVO;
import com.sportbet.report.domain.vo.RebateReportVO;
import com.sportbet.report.domain.vo.ReportPageVO;
import com.sportbet.report.domain.vo.ThirdPartyGameReportSummaryVO;
import com.sportbet.report.domain.vo.ThirdPartyGameReportVO;
import com.sportbet.report.service.PersonalReportService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "PersonalReport", description = "个人报表")
@RestController
@RequestMapping("/api/report")
@PreAuthorize("hasRole('USER') or hasRole('AGENT_LEVEL_1') or hasRole('AGENT_LEVEL_2') or hasRole('OPERATOR') or hasRole('ADMIN')")
public class PersonalReportController {

    private final PersonalReportService personalReportService;
    private final AgentService agentService;

    public PersonalReportController(PersonalReportService personalReportService,
                                    AgentService agentService) {
        this.personalReportService = personalReportService;
        this.agentService = agentService;
    }

    @Operation(summary = "返水报表")
    @GetMapping("/rebate")
    public Result<ReportPageVO<RebateReportVO, RebateReportSummaryVO>> rebate(PersonalReportQueryDTO query) {
        return Result.success(personalReportService.listRebate(currentUserId(), query));
    }

    @Operation(summary = "活跃会员报表（直属一级）")
    @GetMapping("/active-members")
    public Result<ReportPageVO<ActiveMemberReportVO, ActiveMemberReportSummaryVO>> activeMembers(PersonalReportQueryDTO query) {
        return Result.success(personalReportService.listActiveMembers(currentUserId(), query));
    }

    @Operation(summary = "第三方游戏报表")
    @GetMapping("/third-party-games")
    public Result<ReportPageVO<ThirdPartyGameReportVO, ThirdPartyGameReportSummaryVO>> thirdPartyGames(PersonalReportQueryDTO query) {
        return Result.success(personalReportService.listThirdPartyGames(currentUserId(), query));
    }

    @Operation(summary = "佣金报表")
    @GetMapping("/commission")
    public Result<PageResult<CommissionVO>> commission(CommissionQueryDTO query) {
        return Result.success(agentService.listCommission(currentUserId(), query));
    }

    private Long currentUserId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return Long.parseLong(authentication.getPrincipal().toString());
    }
}
