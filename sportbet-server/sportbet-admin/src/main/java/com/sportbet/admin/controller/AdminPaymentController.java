package com.sportbet.admin.controller;

import com.sportbet.admin.domain.dto.AdminOrderQueryDTO;
import com.sportbet.admin.domain.vo.AdminActionResultVO;
import com.sportbet.admin.domain.vo.AdminPaymentChannelStatsVO;
import com.sportbet.admin.domain.vo.AdminPaymentDetailVO;
import com.sportbet.admin.domain.vo.AdminRechargeReportVO;
import com.sportbet.admin.security.AdminSecurityExpressions;
import com.sportbet.admin.service.AdminService;
import com.sportbet.common.result.PageResult;
import com.sportbet.common.result.Result;
import com.sportbet.payment.domain.entity.RechargeOrder;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "Admin", description = "平台运营后台")
@RestController
@RequestMapping("/api/admin/payment")
public class AdminPaymentController {

    private final AdminService adminService;

    public AdminPaymentController(AdminService adminService) {
        this.adminService = adminService;
    }

    @Operation(summary = "充值订单列表")
    @GetMapping("/recharge")
    @PreAuthorize(AdminSecurityExpressions.READ)
    public Result<PageResult<RechargeOrder>> recharge(AdminOrderQueryDTO query) {
        return Result.success(adminService.listRechargeOrders(query));
    }

    @Operation(summary = "充值订单详情")
    @GetMapping("/detail/{orderNo}")
    @PreAuthorize(AdminSecurityExpressions.READ)
    public Result<AdminPaymentDetailVO> detail(@PathVariable String orderNo) {
        return Result.success(adminService.getPaymentDetail(orderNo));
    }

    @Operation(summary = "重发支付回调")
    @PostMapping("/resend-callback")
    @PreAuthorize(AdminSecurityExpressions.WRITE)
    public Result<AdminActionResultVO> resendCallback(String orderNo) {
        return Result.success(adminService.resendPaymentCallback(orderNo));
    }

    @Operation(summary = "支付渠道统计")
    @GetMapping("/channel-stats")
    @PreAuthorize(AdminSecurityExpressions.READ)
    public Result<List<AdminPaymentChannelStatsVO>> channelStats(AdminOrderQueryDTO query) {
        return Result.success(adminService.listPaymentChannelStats(query));
    }

    @Operation(summary = "充值报表")
    @GetMapping("/recharge-report")
    @PreAuthorize(AdminSecurityExpressions.READ)
    public Result<PageResult<AdminRechargeReportVO>> rechargeReport(AdminOrderQueryDTO query) {
        return Result.success(adminService.listRechargeReport(query));
    }
}
