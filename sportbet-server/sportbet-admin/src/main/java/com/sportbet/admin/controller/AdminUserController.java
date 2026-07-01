package com.sportbet.admin.controller;

import com.sportbet.admin.domain.dto.AdminUserActionDTO;
import com.sportbet.admin.domain.dto.AdminUserQueryDTO;
import com.sportbet.admin.domain.vo.AdminActionResultVO;
import com.sportbet.admin.domain.vo.AdminUserVO;
import com.sportbet.admin.security.AdminSecurityExpressions;
import com.sportbet.admin.service.AdminService;
import com.sportbet.common.result.PageResult;
import com.sportbet.common.result.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Admin", description = "平台运营后台")
@RestController
@RequestMapping("/api/admin/user")
public class AdminUserController {

    private final AdminService adminService;

    public AdminUserController(AdminService adminService) {
        this.adminService = adminService;
    }

    @Operation(summary = "用户列表")
    @GetMapping("/list")
    @PreAuthorize(AdminSecurityExpressions.READ)
    public Result<PageResult<AdminUserVO>> list(AdminUserQueryDTO query) {
        return Result.success(adminService.listUsers(query));
    }

    @Operation(summary = "用户详情")
    @GetMapping("/detail/{userId}")
    @PreAuthorize(AdminSecurityExpressions.READ)
    public Result<AdminUserVO> detail(@PathVariable Long userId) {
        return Result.success(adminService.getUserDetail(userId));
    }

    @Operation(summary = "冻结用户")
    @PostMapping("/freeze")
    @PreAuthorize(AdminSecurityExpressions.WRITE)
    public Result<AdminActionResultVO> freeze(@Valid @RequestBody AdminUserActionDTO request) {
        return Result.success(adminService.freezeUser(request));
    }

    @Operation(summary = "解冻用户")
    @PostMapping("/unfreeze")
    @PreAuthorize(AdminSecurityExpressions.WRITE)
    public Result<AdminActionResultVO> unfreeze(@Valid @RequestBody AdminUserActionDTO request) {
        return Result.success(adminService.unfreezeUser(request));
    }
}
