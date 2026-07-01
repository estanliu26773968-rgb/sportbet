package com.sportbet.agent.commission.controller;

import com.sportbet.agent.commission.domain.vo.AgentTeamReportVO;
import com.sportbet.agent.commission.service.AgentCommissionService;
import com.sportbet.common.result.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "AgentTeamReport", description = "代理团队报表")
@RestController
@RequestMapping("/api/agent/team")
public class AgentTeamReportController {

    private final AgentCommissionService commissionService;

    public AgentTeamReportController(AgentCommissionService commissionService) {
        this.commissionService = commissionService;
    }

    @Operation(summary = "团队报表")
    @GetMapping("/report")
    @PreAuthorize("hasRole('USER') or hasRole('AGENT_LEVEL_1') or hasRole('AGENT_LEVEL_2') or hasRole('ADMIN')")
    public Result<AgentTeamReportVO> report() {
        return Result.success(commissionService.getTeamReport(currentUserId()));
    }

    private Long currentUserId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return Long.parseLong(authentication.getPrincipal().toString());
    }
}
