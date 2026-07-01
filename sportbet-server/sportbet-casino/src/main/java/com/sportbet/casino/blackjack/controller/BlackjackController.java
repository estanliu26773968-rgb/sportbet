package com.sportbet.casino.blackjack.controller;

import com.sportbet.casino.blackjack.domain.dto.BjActionDTO;
import com.sportbet.casino.blackjack.domain.dto.BjStartDTO;
import com.sportbet.casino.blackjack.domain.vo.BjGameStateVO;
import com.sportbet.casino.blackjack.domain.vo.BjSettlementVO;
import com.sportbet.casino.blackjack.service.BlackjackService;
import com.sportbet.common.result.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Blackjack", description = "21点")
@RestController
@RequestMapping("/api/casino/bj")
@PreAuthorize("hasRole('USER') or hasRole('AGENT_LEVEL_1') or hasRole('AGENT_LEVEL_2') or hasRole('OPERATOR') or hasRole('ADMIN')")
public class BlackjackController {

    private final BlackjackService blackjackService;

    public BlackjackController(BlackjackService blackjackService) {
        this.blackjackService = blackjackService;
    }

    @Operation(summary = "开始游戏")
    @PostMapping("/start")
    public Result<BjGameStateVO> start(@Valid @RequestBody BjStartDTO request,
                                       HttpServletRequest httpRequest) {
        return Result.success(blackjackService.start(currentUserId(), resolveClientIp(httpRequest), request));
    }

    @Operation(summary = "玩家操作")
    @PostMapping("/action")
    public Result<BjGameStateVO> action(@Valid @RequestBody BjActionDTO request) {
        return Result.success(blackjackService.action(currentUserId(), request));
    }

    @Operation(summary = "结算结果")
    @GetMapping("/result/{orderNo}")
    public Result<BjSettlementVO> result(@PathVariable String orderNo) {
        return Result.success(blackjackService.getResult(currentUserId(), orderNo));
    }

    private Long currentUserId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return Long.parseLong(authentication.getPrincipal().toString());
    }

    private String resolveClientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}
