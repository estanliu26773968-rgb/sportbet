package com.sportbet.admin.controller;

import com.sportbet.admin.domain.dto.AdminOrderQueryDTO;
import com.sportbet.admin.domain.vo.AdminActionResultVO;
import com.sportbet.admin.domain.vo.AdminOrderSummaryVO;
import com.sportbet.admin.security.AdminSecurityExpressions;
import com.sportbet.admin.service.AdminService;
import com.sportbet.common.result.PageResult;
import com.sportbet.common.result.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Admin", description = "平台运营后台")
@RestController
@RequestMapping("/api/admin/crypto")
public class AdminCryptoController {

    private final AdminService adminService;

    public AdminCryptoController(AdminService adminService) {
        this.adminService = adminService;
    }

    @Operation(summary = "USDT充值记录")
    @GetMapping("/recharge")
    @PreAuthorize(AdminSecurityExpressions.READ)
    public Result<PageResult<AdminOrderSummaryVO>> recharge(AdminOrderQueryDTO query) {
        return Result.success(adminService.listCryptoRecharge(query));
    }

    @Operation(summary = "USDT提现记录")
    @GetMapping("/withdraw")
    @PreAuthorize(AdminSecurityExpressions.READ)
    public Result<PageResult<AdminOrderSummaryVO>> withdraw(AdminOrderQueryDTO query) {
        return Result.success(adminService.listCryptoWithdraw(query));
    }

    @Operation(summary = "重推链上回调")
    @PostMapping("/resend-callback")
    @PreAuthorize(AdminSecurityExpressions.WRITE)
    public Result<AdminActionResultVO> resendCallback(String rechargeNo) {
        return Result.success(adminService.resendCryptoCallback(rechargeNo));
    }
}
