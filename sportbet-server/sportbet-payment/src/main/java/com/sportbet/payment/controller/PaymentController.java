package com.sportbet.payment.controller;

import com.sportbet.common.result.PageResult;
import com.sportbet.common.result.Result;
import com.sportbet.payment.domain.dto.DepositCreateDTO;
import com.sportbet.payment.domain.dto.PaymentHistoryQueryDTO;
import com.sportbet.payment.domain.dto.RechargeCreateDTO;
import com.sportbet.payment.domain.dto.ReconciliationQueryDTO;
import com.sportbet.payment.domain.dto.WithdrawCreateDTO;
import com.sportbet.payment.domain.vo.DepositHistoryVO;
import com.sportbet.payment.domain.vo.DepositResultVO;
import com.sportbet.payment.domain.vo.PaymentChannelVO;
import com.sportbet.payment.domain.vo.RechargeCreateVO;
import com.sportbet.payment.domain.vo.RechargeOrderVO;
import com.sportbet.payment.domain.vo.ReconciliationVO;
import com.sportbet.payment.domain.vo.WithdrawHistoryVO;
import com.sportbet.payment.domain.vo.WithdrawResultVO;
import com.sportbet.payment.service.PaymentService;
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

import java.util.List;

@Tag(name = "Payment", description = "法币充值接口")
@RestController
@RequestMapping("/api/payment")
@PreAuthorize("hasRole('USER') or hasRole('AGENT_LEVEL_1') or hasRole('AGENT_LEVEL_2') or hasRole('OPERATOR') or hasRole('ADMIN')")
public class PaymentController {

    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @Operation(summary = "创建充值订单")
    @PostMapping("/recharge")
    public Result<RechargeCreateVO> recharge(@Valid @RequestBody RechargeCreateDTO request,
                                             HttpServletRequest httpRequest) {
        return Result.success(paymentService.createRecharge(
                currentUserId(), resolveClientIp(httpRequest), request));
    }

    @Operation(summary = "APP充值（模拟回调入账）")
    @PostMapping("/deposit")
    public Result<DepositResultVO> deposit(@Valid @RequestBody DepositCreateDTO request,
                                           HttpServletRequest httpRequest) {
        return Result.success(paymentService.createDeposit(
                currentUserId(), resolveClientIp(httpRequest), request));
    }

    @Operation(summary = "APP提现（冻结+审核+扣款）")
    @PostMapping("/withdraw")
    public Result<WithdrawResultVO> withdraw(@Valid @RequestBody WithdrawCreateDTO request,
                                             HttpServletRequest httpRequest) {
        return Result.success(paymentService.createWithdraw(
                currentUserId(), resolveClientIp(httpRequest), request));
    }

    @Operation(summary = "充值记录分页")
    @GetMapping("/deposit/history")
    public Result<PageResult<DepositHistoryVO>> depositHistory(PaymentHistoryQueryDTO query) {
        return Result.success(paymentService.listDepositHistory(currentUserId(), query));
    }

    @Operation(summary = "提现记录分页")
    @GetMapping("/withdraw/history")
    public Result<PageResult<WithdrawHistoryVO>> withdrawHistory(PaymentHistoryQueryDTO query) {
        return Result.success(paymentService.listWithdrawHistory(currentUserId(), query));
    }

    @Operation(summary = "查询充值订单")
    @GetMapping("/order/{orderNo}")
    public Result<RechargeOrderVO> order(@PathVariable String orderNo) {
        return Result.success(paymentService.getOrder(orderNo, currentUserId()));
    }

    @Operation(summary = "可用支付渠道列表")
    @GetMapping("/channel/list")
    public Result<List<PaymentChannelVO>> channels() {
        return Result.success(paymentService.listChannels());
    }

    @Operation(summary = "对账记录查询")
    @GetMapping("/reconciliation")
    public Result<PageResult<ReconciliationVO>> reconciliation(ReconciliationQueryDTO query) {
        return Result.success(paymentService.listReconciliation(query));
    }

    private Long currentUserId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return Long.parseLong(authentication.getPrincipal().toString());
    }

    private String resolveClientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (StringUtils.hasText(forwarded)) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}
