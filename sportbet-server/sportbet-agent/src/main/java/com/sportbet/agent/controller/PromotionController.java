package com.sportbet.agent.controller;

import com.sportbet.agent.domain.vo.PromotionTeamVO;
import com.sportbet.agent.service.AgentService;
import com.sportbet.common.result.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Promotion", description = "推广中心")
@RestController
@RequestMapping("/api/promotion")
public class PromotionController {

    private final AgentService agentService;

    public PromotionController(AgentService agentService) {
        this.agentService = agentService;
    }

    @Operation(summary = "推广团队概览")
    @GetMapping("/team")
    @PreAuthorize("hasRole('USER') or hasRole('AGENT_LEVEL_1') or hasRole('AGENT_LEVEL_2') or hasRole('ADMIN')")
    public Result<PromotionTeamVO> team() {
        return Result.success(agentService.getPromotionTeam(currentUserId()));
    }

    private Long currentUserId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return Long.parseLong(authentication.getPrincipal().toString());
    }
}
