package com.sportbet.admin.controller;

import com.sportbet.admin.domain.dto.AdminFreezeQueryDTO;
import com.sportbet.admin.domain.dto.AdminLedgerQueryDTO;
import com.sportbet.admin.domain.dto.AdminWalletAdjustDTO;
import com.sportbet.admin.domain.dto.AdminWalletQueryDTO;
import com.sportbet.admin.domain.vo.AdminActionResultVO;
import com.sportbet.admin.domain.vo.AdminWalletAuditVO;
import com.sportbet.admin.domain.vo.AdminWalletDetailVO;
import com.sportbet.admin.domain.vo.AdminWalletFreezeVO;
import com.sportbet.admin.domain.vo.AdminWalletVO;
import com.sportbet.admin.security.AdminSecurityExpressions;
import com.sportbet.admin.service.AdminService;
import com.sportbet.common.result.PageResult;
import com.sportbet.common.result.Result;
import com.sportbet.wallet.domain.vo.LedgerVO;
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

@Tag(name = "Admin", description = "平台运营后台")
@RestController
@RequestMapping("/api/admin/wallet")
public class AdminWalletController {

    private final AdminService adminService;

    public AdminWalletController(AdminService adminService) {
        this.adminService = adminService;
    }

    @Operation(summary = "钱包列表")
    @GetMapping("/list")
    @PreAuthorize(AdminSecurityExpressions.READ)
    public Result<PageResult<AdminWalletVO>> list(AdminWalletQueryDTO query) {
        return Result.success(adminService.listWallets(query));
    }

    @Operation(summary = "账变流水")
    @GetMapping("/ledger")
    @PreAuthorize(AdminSecurityExpressions.READ)
    public Result<PageResult<LedgerVO>> ledger(AdminLedgerQueryDTO query) {
        return Result.success(adminService.listLedgers(query));
    }

    @Operation(summary = "钱包详情")
    @GetMapping("/detail/{userId}")
    @PreAuthorize(AdminSecurityExpressions.READ)
    public Result<AdminWalletDetailVO> detail(@PathVariable Long userId) {
        return Result.success(adminService.getWalletDetail(userId));
    }

    @Operation(summary = "人工调账")
    @PostMapping("/adjust")
    @PreAuthorize(AdminSecurityExpressions.WRITE)
    public Result<AdminActionResultVO> adjust(@Valid @RequestBody AdminWalletAdjustDTO request) {
        return Result.success(adminService.manualAdjust(request, currentOperatorId()));
    }

    @Operation(summary = "冻结记录")
    @GetMapping("/freeze")
    @PreAuthorize(AdminSecurityExpressions.READ)
    public Result<PageResult<AdminWalletFreezeVO>> freeze(AdminFreezeQueryDTO query) {
        return Result.success(adminService.listFreezeRecords(query));
    }

    @Operation(summary = "解冻记录")
    @GetMapping("/unfreeze")
    @PreAuthorize(AdminSecurityExpressions.READ)
    public Result<PageResult<AdminWalletFreezeVO>> unfreeze(AdminFreezeQueryDTO query) {
        return Result.success(adminService.listUnfreezeRecords(query));
    }

    @Operation(summary = "资金审计")
    @GetMapping("/audit")
    @PreAuthorize(AdminSecurityExpressions.READ)
    public Result<PageResult<AdminWalletAuditVO>> audit(AdminWalletQueryDTO query) {
        return Result.success(adminService.listWalletAudit(query));
    }

    private Long currentOperatorId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || authentication.getPrincipal() == null) {
            return null;
        }
        return Long.parseLong(String.valueOf(authentication.getPrincipal()));
    }
}
