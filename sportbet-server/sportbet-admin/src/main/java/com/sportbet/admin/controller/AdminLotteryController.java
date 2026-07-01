package com.sportbet.admin.controller;

import com.sportbet.admin.domain.dto.AdminOrderQueryDTO;
import com.sportbet.admin.domain.dto.AdminResettleDTO;
import com.sportbet.admin.domain.vo.AdminActionResultVO;
import com.sportbet.admin.domain.vo.AdminOrderSummaryVO;
import com.sportbet.admin.security.AdminSecurityExpressions;
import com.sportbet.admin.service.AdminService;
import com.sportbet.common.result.PageResult;
import com.sportbet.common.result.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Admin", description = "平台运营后台")
@RestController
@RequestMapping("/api/admin/lottery")
public class AdminLotteryController {

    private final AdminService adminService;

    public AdminLotteryController(AdminService adminService) {
        this.adminService = adminService;
    }

    @Operation(summary = "彩票订单列表")
    @GetMapping("/order")
    @PreAuthorize(AdminSecurityExpressions.READ)
    public Result<PageResult<AdminOrderSummaryVO>> order(AdminOrderQueryDTO query) {
        return Result.success(adminService.listLotteryOrders(query));
    }

    @Operation(summary = "追号记录")
    @GetMapping("/chase")
    @PreAuthorize(AdminSecurityExpressions.READ)
    public Result<PageResult<AdminOrderSummaryVO>> chase(AdminOrderQueryDTO query) {
        return Result.success(adminService.listLotteryChase(query));
    }

    @Operation(summary = "彩票重新派奖")
    @PostMapping("/resettle")
    @PreAuthorize(AdminSecurityExpressions.WRITE)
    public Result<AdminActionResultVO> resettle(@Valid @RequestBody AdminResettleDTO request) {
        return Result.success(adminService.resettleLottery(request));
    }
}
