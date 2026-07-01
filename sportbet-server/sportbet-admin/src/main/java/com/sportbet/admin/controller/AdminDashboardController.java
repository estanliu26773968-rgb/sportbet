package com.sportbet.admin.controller;

import com.sportbet.admin.domain.vo.AdminDashboardVO;
import com.sportbet.admin.security.AdminSecurityExpressions;
import com.sportbet.admin.service.AdminService;
import com.sportbet.common.result.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Admin", description = "平台运营后台")
@RestController
@RequestMapping("/api/admin/dashboard")
public class AdminDashboardController {

    private final AdminService adminService;

    public AdminDashboardController(AdminService adminService) {
        this.adminService = adminService;
    }

    @Operation(summary = "运营仪表盘")
    @GetMapping
    @PreAuthorize(AdminSecurityExpressions.READ)
    public Result<AdminDashboardVO> dashboard() {
        return Result.success(adminService.getDashboard());
    }
}
