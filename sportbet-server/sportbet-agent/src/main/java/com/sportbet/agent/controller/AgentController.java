package com.sportbet.agent.controller;

import com.sportbet.agent.domain.dto.CommissionQueryDTO;
import com.sportbet.agent.domain.dto.InviteDTO;
import com.sportbet.agent.domain.vo.AgentInfoVO;
import com.sportbet.agent.domain.vo.AgentReportVO;
import com.sportbet.agent.domain.vo.CommissionVO;
import com.sportbet.agent.domain.vo.InviteVO;
import com.sportbet.agent.domain.vo.TeamMemberVO;
import com.sportbet.agent.service.AgentService;
import com.sportbet.common.result.PageResult;
import com.sportbet.common.result.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "Agent", description = "多级代理与佣金")
@RestController
@RequestMapping("/api/agent")
public class AgentController {

    private final AgentService agentService;

    public AgentController(AgentService agentService) {
        this.agentService = agentService;
    }

    @Operation(summary = "代理信息")
    @GetMapping("/info")
    @PreAuthorize("hasRole('USER') or hasRole('AGENT_LEVEL_1') or hasRole('AGENT_LEVEL_2') or hasRole('ADMIN')")
    public Result<AgentInfoVO> info() {
        return Result.success(agentService.getAgentInfo(currentUserId()));
    }

    @Operation(summary = "我的下级")
    @GetMapping("/team")
    @PreAuthorize("hasRole('USER') or hasRole('AGENT_LEVEL_1') or hasRole('AGENT_LEVEL_2') or hasRole('ADMIN')")
    public Result<List<TeamMemberVO>> team() {
        return Result.success(agentService.getTeam(currentUserId()));
    }

    @Operation(summary = "代理报表")
    @GetMapping("/report")
    @PreAuthorize("hasRole('USER') or hasRole('AGENT_LEVEL_1') or hasRole('AGENT_LEVEL_2') or hasRole('ADMIN')")
    public Result<AgentReportVO> report() {
        return Result.success(agentService.getReport(currentUserId()));
    }

    @Operation(summary = "佣金记录")
    @GetMapping("/commission")
    @PreAuthorize("hasRole('USER') or hasRole('AGENT_LEVEL_1') or hasRole('AGENT_LEVEL_2') or hasRole('ADMIN')")
    public Result<PageResult<CommissionVO>> commission(CommissionQueryDTO query) {
        return Result.success(agentService.listCommission(currentUserId(), query));
    }

    @Operation(summary = "邀请码绑定/分享")
    @PostMapping("/invite")
    public Result<InviteVO> invite(@Valid @RequestBody(required = false) InviteDTO request) {
        return Result.success(agentService.invite(currentUserId(), request == null ? new InviteDTO() : request));
    }

    private Long currentUserId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return Long.parseLong(authentication.getPrincipal().toString());
    }
}
