package com.sportbet.admin.controller;

import com.sportbet.admin.domain.dto.AdminRiskQueryDTO;
import com.sportbet.admin.domain.dto.AdminUserActionDTO;
import com.sportbet.admin.domain.vo.AdminActionResultVO;
import com.sportbet.admin.domain.vo.AdminRiskUserVO;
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
@RequestMapping("/api/admin/risk")
public class AdminRiskController {

    private final AdminService adminService;

    public AdminRiskController(AdminService adminService) {
        this.adminService = adminService;
    }

    @Operation(summary = "风控用户列表")
    @GetMapping("/user")
    @PreAuthorize(AdminSecurityExpressions.READ)
    public Result<PageResult<AdminRiskUserVO>> user(AdminRiskQueryDTO query) {
        return Result.success(adminService.listRiskUsers(query));
    }

    @Operation(summary = "风控冻结")
    @PostMapping("/freeze")
    @PreAuthorize(AdminSecurityExpressions.RISK)
    public Result<AdminActionResultVO> freeze(@Valid @RequestBody AdminUserActionDTO request) {
        return Result.success(adminService.riskFreeze(request));
    }

    @Operation(summary = "风控解冻")
    @PostMapping("/unfreeze")
    @PreAuthorize(AdminSecurityExpressions.RISK)
    public Result<AdminActionResultVO> unfreeze(@Valid @RequestBody AdminUserActionDTO request) {
        return Result.success(adminService.riskUnfreeze(request));
    }
}
