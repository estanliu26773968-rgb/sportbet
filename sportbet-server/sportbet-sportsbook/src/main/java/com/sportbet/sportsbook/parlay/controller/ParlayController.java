package com.sportbet.sportsbook.parlay.controller;

import com.sportbet.common.result.PageResult;
import com.sportbet.common.result.Result;
import com.sportbet.sportsbook.parlay.domain.dto.ParlayCancelDTO;
import com.sportbet.sportsbook.parlay.domain.dto.ParlayOrderQueryDTO;
import com.sportbet.sportsbook.parlay.domain.dto.ParlayPlaceDTO;
import com.sportbet.sportsbook.parlay.domain.vo.ParlayOrderVO;
import com.sportbet.sportsbook.parlay.domain.vo.ParlayPlaceVO;
import com.sportbet.sportsbook.parlay.service.ParlayService;
import com.sportbet.sportsbook.parlay.service.ParlaySettlementService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Parlay", description = "体育串关投注")
@RestController
@RequestMapping("/api/parlay")
@PreAuthorize("hasRole('USER') or hasRole('AGENT_LEVEL_1') or hasRole('AGENT_LEVEL_2') or hasRole('OPERATOR') or hasRole('ADMIN')")
public class ParlayController {

    private final ParlayService parlayService;
    private final ParlaySettlementService parlaySettlementService;

    public ParlayController(ParlayService parlayService,
                            ParlaySettlementService parlaySettlementService) {
        this.parlayService = parlayService;
        this.parlaySettlementService = parlaySettlementService;
    }

    @Operation(summary = "串关下注")
    @PostMapping("/place")
    public Result<ParlayPlaceVO> place(@Valid @RequestBody ParlayPlaceDTO request,
                                       HttpServletRequest httpRequest) {
        ParlayPlaceVO result = parlayService.placeParlayBet(
                currentUserId(), resolveClientIp(httpRequest), request);
        return Result.success(result);
    }

    @Operation(summary = "串关订单详情")
    @GetMapping("/order/{orderNo}")
    public Result<ParlayOrderVO> orderDetail(@PathVariable String orderNo) {
        return Result.success(parlayService.getOrderDetail(currentUserId(), orderNo));
    }

    @Operation(summary = "取消串关（已接单退本）")
    @PostMapping("/cancel")
    public Result<ParlayOrderVO> cancel(@Valid @RequestBody ParlayCancelDTO request) {
        Long userId = currentUserId();
        parlayService.getOrderDetail(userId, request.getOrderNo());
        String reason = StringUtils.hasText(request.getReason()) ? request.getReason() : "用户取消";
        parlaySettlementService.cancelParlayOrder(request.getOrderNo(), reason);
        return Result.success(parlayService.getOrderDetail(userId, request.getOrderNo()));
    }

    @Operation(summary = "串关订单列表")
    @GetMapping("/list")
    public Result<PageResult<ParlayOrderVO>> list(ParlayOrderQueryDTO query) {
        return Result.success(parlayService.listOrders(currentUserId(), query));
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
