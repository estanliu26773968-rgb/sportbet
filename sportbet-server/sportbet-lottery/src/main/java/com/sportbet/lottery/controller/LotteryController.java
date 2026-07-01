package com.sportbet.lottery.controller;

import com.sportbet.common.result.PageResult;
import com.sportbet.common.result.Result;
import com.sportbet.lottery.domain.dto.BetDTO;
import com.sportbet.lottery.domain.dto.ChaseCancelDTO;
import com.sportbet.lottery.domain.dto.ChaseDTO;
import com.sportbet.lottery.domain.dto.OrderQueryDTO;
import com.sportbet.lottery.domain.vo.BetCreateVO;
import com.sportbet.lottery.domain.vo.ChaseCreateVO;
import com.sportbet.lottery.domain.vo.IssueVO;
import com.sportbet.lottery.domain.vo.OrderDetailVO;
import com.sportbet.lottery.domain.vo.OrderVO;
import com.sportbet.lottery.service.LotteryService;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Lottery", description = "彩票模块-双色球")
@RestController
@RequestMapping("/api/lottery")
@PreAuthorize("hasRole('USER') or hasRole('AGENT_LEVEL_1') or hasRole('AGENT_LEVEL_2') or hasRole('OPERATOR') or hasRole('ADMIN')")
public class LotteryController {

    private final LotteryService lotteryService;

    public LotteryController(LotteryService lotteryService) {
        this.lotteryService = lotteryService;
    }

    @Operation(summary = "当前销售期号")
    @GetMapping("/issue/current")
    public Result<IssueVO> currentIssue(@RequestParam(defaultValue = "SSQ") String lotteryType) {
        return Result.success(lotteryService.getCurrentIssue(lotteryType));
    }

    @Operation(summary = "普通投注")
    @PostMapping("/bet")
    public Result<BetCreateVO> bet(@Valid @RequestBody BetDTO request, HttpServletRequest httpRequest) {
        return Result.success(lotteryService.placeBet(currentUserId(), clientIp(httpRequest), request));
    }

    @Operation(summary = "追号投注")
    @PostMapping("/chase")
    public Result<ChaseCreateVO> chase(@Valid @RequestBody ChaseDTO request, HttpServletRequest httpRequest) {
        return Result.success(lotteryService.placeChase(currentUserId(), clientIp(httpRequest), request));
    }

    @Operation(summary = "取消追号")
    @PostMapping("/chase/cancel")
    public Result<Void> cancelChase(@Valid @RequestBody ChaseCancelDTO request) {
        lotteryService.cancelChase(currentUserId(), request);
        return Result.success();
    }

    @Operation(summary = "订单列表")
    @GetMapping("/order/list")
    public Result<PageResult<OrderVO>> listOrders(OrderQueryDTO query) {
        return Result.success(lotteryService.listOrders(currentUserId(), query));
    }

    @Operation(summary = "订单详情")
    @GetMapping("/order/detail/{orderNo}")
    public Result<OrderDetailVO> orderDetail(@PathVariable String orderNo) {
        return Result.success(lotteryService.getOrderDetail(currentUserId(), orderNo));
    }

    private Long currentUserId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return Long.parseLong(authentication.getPrincipal().toString());
    }

    private String clientIp(HttpServletRequest request) {
        return request.getRemoteAddr();
    }
}
