package com.sportbet.casino.controller;

import com.sportbet.common.result.PageResult;
import com.sportbet.common.result.Result;
import com.sportbet.casino.domain.dto.CasinoBetDTO;
import com.sportbet.casino.domain.dto.CasinoOrderQueryDTO;
import com.sportbet.casino.domain.vo.CasinoBetCreateVO;
import com.sportbet.casino.domain.vo.CasinoOrderVO;
import com.sportbet.casino.domain.vo.CasinoSessionVO;
import com.sportbet.casino.domain.vo.CasinoTableVO;
import com.sportbet.casino.service.CasinoService;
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

@Tag(name = "Casino", description = "真人娱乐场")
@RestController
@RequestMapping("/api/casino")
@PreAuthorize("hasRole('USER') or hasRole('AGENT_LEVEL_1') or hasRole('AGENT_LEVEL_2') or hasRole('OPERATOR') or hasRole('ADMIN')")
public class CasinoController {

    private final CasinoService casinoService;

    public CasinoController(CasinoService casinoService) {
        this.casinoService = casinoService;
    }

    @Operation(summary = "桌台列表")
    @GetMapping("/table/list")
    public Result<List<CasinoTableVO>> tableList() {
        return Result.success(casinoService.listTables());
    }

    @Operation(summary = "获取桌台会话")
    @GetMapping("/session/{tableId}")
    public Result<CasinoSessionVO> session(@PathVariable Long tableId, HttpServletRequest request) {
        return Result.success(casinoService.getSession(currentUserId(), tableId, resolveClientIp(request)));
    }

    @Operation(summary = "下注")
    @PostMapping("/bet")
    public Result<CasinoBetCreateVO> bet(@Valid @RequestBody CasinoBetDTO request, HttpServletRequest httpRequest) {
        return Result.success(casinoService.placeBet(currentUserId(), resolveClientIp(httpRequest), request));
    }

    @Operation(summary = "订单列表")
    @GetMapping("/order/list")
    public Result<PageResult<CasinoOrderVO>> orderList(CasinoOrderQueryDTO query) {
        return Result.success(casinoService.listOrders(currentUserId(), query));
    }

    @Operation(summary = "订单详情")
    @GetMapping("/order/detail/{orderNo}")
    public Result<CasinoOrderVO> orderDetail(@PathVariable String orderNo) {
        return Result.success(casinoService.getOrderDetail(currentUserId(), orderNo));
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
