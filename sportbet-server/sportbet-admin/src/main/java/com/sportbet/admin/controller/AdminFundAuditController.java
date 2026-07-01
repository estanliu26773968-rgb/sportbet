package com.sportbet.admin.controller;

import com.sportbet.admin.domain.dto.AdminFundOverviewQueryDTO;
import com.sportbet.admin.domain.dto.AdminFundReconcileQueryDTO;
import com.sportbet.admin.domain.dto.AdminLedgerQueryDTO;
import com.sportbet.admin.domain.vo.AdminFundChainTraceVO;
import com.sportbet.admin.domain.vo.AdminFundOverviewVO;
import com.sportbet.admin.domain.vo.AdminWalletAuditVO;
import com.sportbet.admin.security.AdminSecurityExpressions;
import com.sportbet.admin.service.AdminService;
import com.sportbet.common.result.PageResult;
import com.sportbet.common.result.Result;
import com.sportbet.wallet.domain.vo.LedgerVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Admin", description = "平台运营后台")
@RestController
@RequestMapping("/api/admin/fund-audit")
public class AdminFundAuditController {

    private final AdminService adminService;

    public AdminFundAuditController(AdminService adminService) {
        this.adminService = adminService;
    }

    @Operation(summary = "用户资金总览")
    @GetMapping("/overview")
    @PreAuthorize(AdminSecurityExpressions.READ)
    public Result<PageResult<AdminFundOverviewVO>> overview(AdminFundOverviewQueryDTO query) {
        return Result.success(adminService.listFundOverview(query));
    }

    @Operation(summary = "账变流水查询")
    @GetMapping("/ledger")
    @PreAuthorize(AdminSecurityExpressions.READ)
    public Result<PageResult<LedgerVO>> ledger(AdminLedgerQueryDTO query) {
        return Result.success(adminService.listFundAuditLedgers(query));
    }

    @Operation(summary = "资金链路追踪")
    @GetMapping("/trace/{orderNo}")
    @PreAuthorize(AdminSecurityExpressions.READ)
    public Result<AdminFundChainTraceVO> trace(@PathVariable String orderNo) {
        return Result.success(adminService.traceFundChain(orderNo));
    }

    @Operation(summary = "对账中心")
    @GetMapping("/reconcile")
    @PreAuthorize(AdminSecurityExpressions.READ)
    public Result<PageResult<AdminWalletAuditVO>> reconcile(AdminFundReconcileQueryDTO query) {
        return Result.success(adminService.listFundReconcile(query));
    }

    @Operation(summary = "导出资金审计数据")
    @GetMapping("/export")
    @PreAuthorize(AdminSecurityExpressions.READ)
    public ResponseEntity<byte[]> export(
            @RequestParam String exportType,
            @RequestParam(defaultValue = "csv") String format,
            AdminLedgerQueryDTO ledgerQuery,
            AdminFundOverviewQueryDTO overviewQuery,
            AdminFundReconcileQueryDTO reconcileQuery) {
        byte[] content = adminService.exportFundAudit(exportType, format, ledgerQuery, overviewQuery, reconcileQuery);
        String filename = adminService.resolveFundAuditExportFilename(exportType, format);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .contentType(MediaType.parseMediaType("text/csv;charset=UTF-8"))
                .body(content);
    }
}
