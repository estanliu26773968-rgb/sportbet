package com.sportbet.sportsbook.controller;

import com.sportbet.common.result.PageResult;
import com.sportbet.common.result.Result;
import com.sportbet.sportsbook.domain.dto.BetCreateDTO;
import com.sportbet.sportsbook.domain.dto.MatchQueryDTO;
import com.sportbet.sportsbook.domain.dto.OrderQueryDTO;
import com.sportbet.sportsbook.domain.vo.BetCreateVO;
import com.sportbet.sportsbook.domain.vo.BetOrderVO;
import com.sportbet.sportsbook.domain.vo.MatchVO;
import com.sportbet.sportsbook.domain.vo.OddsVO;
import com.sportbet.sportsbook.service.SportsbookService;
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

import java.util.List;

@Tag(name = "Sportsbook", description = "体育赛事投注")
@RestController
@RequestMapping("/api/sportsbook")
@PreAuthorize("hasRole('USER') or hasRole('AGENT_LEVEL_1') or hasRole('AGENT_LEVEL_2') or hasRole('OPERATOR') or hasRole('ADMIN')")
public class SportsbookController {

    private final SportsbookService sportsbookService;

    public SportsbookController(SportsbookService sportsbookService) {
        this.sportsbookService = sportsbookService;
    }

    @Operation(summary = "赛事列表")
    @GetMapping("/match/list")
    public Result<PageResult<MatchVO>> listMatches(MatchQueryDTO query) {
        return Result.success(sportsbookService.listMatches(query));
    }

    @Operation(summary = "赛事详情")
    @GetMapping("/match/detail/{matchId}")
    public Result<MatchVO> matchDetail(@PathVariable Long matchId) {
        return Result.success(sportsbookService.getMatchDetail(matchId));
    }

    @Operation(summary = "赛事赔率")
    @GetMapping("/odds/{matchId}")
    public Result<List<OddsVO>> odds(@PathVariable Long matchId) {
        return Result.success(sportsbookService.getOdds(matchId));
    }

    @Operation(summary = "下注")
    @PostMapping("/bet")
    public Result<BetCreateVO> bet(@Valid @RequestBody BetCreateDTO request, HttpServletRequest httpRequest) {
        return Result.success(sportsbookService.placeBet(
                currentUserId(), resolveClientIp(httpRequest), request));
    }

    @Operation(summary = "订单列表")
    @GetMapping("/order/list")
    public Result<PageResult<BetOrderVO>> orderList(OrderQueryDTO query) {
        return Result.success(sportsbookService.listOrders(currentUserId(), query));
    }

    @Operation(summary = "订单详情")
    @GetMapping("/order/detail/{orderNo}")
    public Result<BetOrderVO> orderDetail(@PathVariable String orderNo) {
        return Result.success(sportsbookService.getOrderDetail(currentUserId(), orderNo));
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
