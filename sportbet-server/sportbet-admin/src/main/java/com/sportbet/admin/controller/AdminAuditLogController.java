package com.sportbet.admin.controller;

import com.sportbet.admin.domain.dto.AdminAuditLogQueryDTO;
import com.sportbet.admin.domain.dto.AdminLedgerQueryDTO;
import com.sportbet.admin.domain.vo.AdminAuditRecordVO;
import com.sportbet.admin.domain.vo.AdminLoginLogVO;
import com.sportbet.admin.domain.vo.AdminOperationLogVO;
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
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Admin", description = "平台运营后台")
@RestController
@RequestMapping("/api/admin/audit")
public class AdminAuditLogController {

    private final AdminService adminService;

    public AdminAuditLogController(AdminService adminService) {
        this.adminService = adminService;
    }

    @Operation(summary = "管理员登录日志")
    @GetMapping("/admin-login")
    @PreAuthorize(AdminSecurityExpressions.READ)
    public Result<PageResult<AdminLoginLogVO>> adminLoginLogs(AdminAuditLogQueryDTO query) {
        return Result.success(adminService.listAdminLoginLogs(query));
    }

    @Operation(summary = "操作日志")
    @GetMapping("/operation")
    @PreAuthorize(AdminSecurityExpressions.READ)
    public Result<PageResult<AdminOperationLogVO>> operationLogs(AdminAuditLogQueryDTO query) {
        return Result.success(adminService.listOperationLogs(query));
    }

    @Operation(summary = "资金日志")
    @GetMapping("/fund")
    @PreAuthorize(AdminSecurityExpressions.READ)
    public Result<PageResult<LedgerVO>> fundLogs(AdminLedgerQueryDTO query) {
        return Result.success(adminService.listLedgers(query));
    }

    @Operation(summary = "审核日志")
    @GetMapping("/audit-record")
    @PreAuthorize(AdminSecurityExpressions.READ)
    public Result<PageResult<AdminAuditRecordVO>> auditRecords(AdminAuditLogQueryDTO query) {
        return Result.success(adminService.listAuditRecords(query));
    }

    @Operation(summary = "导出日志 Excel")
    @GetMapping("/export")
    @PreAuthorize(AdminSecurityExpressions.READ)
    public ResponseEntity<byte[]> exportLogs(
            @RequestParam String logType,
            AdminAuditLogQueryDTO query) {
        byte[] content = adminService.exportAuditLogs(logType, query);
        String filename = adminService.resolveAuditExportFilename(logType);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .contentType(MediaType.parseMediaType("text/csv;charset=UTF-8"))
                .body(content);
    }
}
