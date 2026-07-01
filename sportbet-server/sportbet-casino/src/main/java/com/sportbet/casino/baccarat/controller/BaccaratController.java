package com.sportbet.casino.baccarat.controller;

import com.sportbet.casino.baccarat.dto.BaccaratBetDTO;
import com.sportbet.casino.baccarat.dto.BaccaratOrderQueryDTO;
import com.sportbet.casino.baccarat.service.BaccaratService;
import com.sportbet.casino.baccarat.vo.BaccaratBetCreateVO;
import com.sportbet.casino.baccarat.vo.BaccaratOrderVO;
import com.sportbet.casino.baccarat.vo.BaccaratRoadmapVO;
import com.sportbet.casino.baccarat.vo.BaccaratRoundVO;
import com.sportbet.casino.baccarat.vo.BaccaratTableVO;
import com.sportbet.common.result.PageResult;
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

import java.util.List;
import java.util.Map;

@Tag(name = "Baccarat", description = "百家乐")
@RestController
@RequestMapping("/api/baccarat")
@PreAuthorize("hasRole('USER') or hasRole('AGENT_LEVEL_1') or hasRole('AGENT_LEVEL_2') or hasRole('OPERATOR') or hasRole('ADMIN')")
public class BaccaratController {

    private final BaccaratService baccaratService;

    public BaccaratController(BaccaratService baccaratService) {
        this.baccaratService = baccaratService;
    }

    @Operation(summary = "玩法赔率配置")
    @GetMapping("/odds")
    public Result<Map<String, Object>> odds() {
        return Result.success(baccaratService.getOddsConfig());
    }

    @Operation(summary = "桌台列表")
    @GetMapping("/tables")
    public Result<List<BaccaratTableVO>> tables() {
        return Result.success(baccaratService.listTables());
    }

    @Operation(summary = "当前局信息")
    @GetMapping("/round/{tableId}")
    public Result<BaccaratRoundVO> round(@PathVariable Long tableId) {
        return Result.success(baccaratService.getCurrentRound(tableId));
    }

    @Operation(summary = "路单")
    @GetMapping("/roadmap/{tableId}")
    public Result<BaccaratRoadmapVO> roadmap(@PathVariable Long tableId) {
        return Result.success(baccaratService.getRoadmap(tableId));
    }

    @Operation(summary = "下注")
    @PostMapping("/bet")
    public Result<BaccaratBetCreateVO> bet(@Valid @RequestBody BaccaratBetDTO request,
                                           HttpServletRequest httpRequest) {
        return Result.success(baccaratService.placeBet(currentUserId(), resolveClientIp(httpRequest), request));
    }

    @Operation(summary = "订单列表")
    @GetMapping("/orders")
    public Result<PageResult<BaccaratOrderVO>> orders(BaccaratOrderQueryDTO query) {
        return Result.success(baccaratService.listOrders(currentUserId(), query));
    }

    @Operation(summary = "订单详情")
    @GetMapping("/orders/{orderNo}")
    public Result<BaccaratOrderVO> orderDetail(@PathVariable String orderNo) {
        return Result.success(baccaratService.getOrderDetail(currentUserId(), orderNo));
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
