package com.sportbet.admin.controller;

import com.sportbet.admin.domain.dto.AdminOrderQueryDTO;
import com.sportbet.admin.domain.dto.AdminWithdrawAuditDTO;
import com.sportbet.admin.domain.vo.AdminActionResultVO;
import com.sportbet.admin.domain.vo.AdminWithdrawDetailVO;
import com.sportbet.admin.domain.vo.AdminWithdrawVO;
import com.sportbet.admin.security.AdminSecurityExpressions;
import com.sportbet.admin.service.AdminService;
import com.sportbet.common.result.PageResult;
import com.sportbet.common.result.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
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

@Tag(name = "Admin", description = "平台运营后台")
@RestController
@RequestMapping("/api/admin/withdraw")
public class AdminWithdrawController {

    private final AdminService adminService;

    public AdminWithdrawController(AdminService adminService) {
        this.adminService = adminService;
    }

    @Operation(summary = "法币提款列表")
    @GetMapping("/fiat")
    @PreAuthorize(AdminSecurityExpressions.READ)
    public Result<PageResult<AdminWithdrawVO>> fiat(AdminOrderQueryDTO query) {
        return Result.success(adminService.listFiatWithdraw(query));
    }

    @Operation(summary = "法币提款详情")
    @GetMapping("/fiat/detail/{orderNo}")
    @PreAuthorize(AdminSecurityExpressions.READ)
    public Result<AdminWithdrawDetailVO> fiatDetail(@PathVariable String orderNo) {
        return Result.success(adminService.getFiatWithdrawDetail(orderNo));
    }

    @Operation(summary = "待审核提款")
    @GetMapping("/pending")
    @PreAuthorize(AdminSecurityExpressions.READ)
    public Result<List<AdminWithdrawVO>> pending(AdminOrderQueryDTO query) {
        return Result.success(adminService.listPendingWithdrawAudits(query));
    }

    @Operation(summary = "提款审核")
    @PostMapping("/audit")
    @PreAuthorize(AdminSecurityExpressions.WRITE)
    public Result<AdminActionResultVO> audit(@Valid @RequestBody AdminWithdrawAuditDTO request) {
        return Result.success(adminService.auditWithdraw(request, currentOperatorId()));
    }

    private Long currentOperatorId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || authentication.getPrincipal() == null) {
            return null;
        }
        return Long.parseLong(String.valueOf(authentication.getPrincipal()));
    }
}
