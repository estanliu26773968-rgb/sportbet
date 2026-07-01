package com.sportbet.admin.controller;

import com.sportbet.admin.domain.dto.AdminPaymentChannelSaveDTO;
import com.sportbet.admin.domain.dto.AdminSystemConfigSaveDTO;
import com.sportbet.admin.domain.vo.AdminActionResultVO;
import com.sportbet.admin.domain.vo.AdminPaymentChannelVO;
import com.sportbet.admin.domain.vo.AdminSystemConfigVO;
import com.sportbet.admin.security.AdminSecurityExpressions;
import com.sportbet.admin.service.AdminService;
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

import java.util.List;

@Tag(name = "Admin", description = "平台运营后台")
@RestController
@RequestMapping("/api/admin/system")
public class AdminSystemController {

    private final AdminService adminService;

    public AdminSystemController(AdminService adminService) {
        this.adminService = adminService;
    }

    @Operation(summary = "支付渠道列表")
    @GetMapping("/payment-channel")
    @PreAuthorize(AdminSecurityExpressions.READ)
    public Result<List<AdminPaymentChannelVO>> paymentChannels() {
        return Result.success(adminService.listAdminPaymentChannels());
    }

    @Operation(summary = "保存支付渠道")
    @PostMapping("/payment-channel/save")
    @PreAuthorize(AdminSecurityExpressions.WRITE)
    public Result<AdminActionResultVO> savePaymentChannel(@Valid @RequestBody AdminPaymentChannelSaveDTO request) {
        return Result.success(adminService.saveAdminPaymentChannel(request));
    }

    @Operation(summary = "获取系统配置")
    @GetMapping("/config/{configKey}")
    @PreAuthorize(AdminSecurityExpressions.READ)
    public Result<AdminSystemConfigVO> getConfig(@PathVariable String configKey) {
        return Result.success(adminService.getAdminSystemConfig(configKey));
    }

    @Operation(summary = "保存系统配置")
    @PostMapping("/config")
    @PreAuthorize(AdminSecurityExpressions.WRITE)
    public Result<AdminActionResultVO> saveConfig(@Valid @RequestBody AdminSystemConfigSaveDTO request) {
        return Result.success(adminService.saveAdminSystemConfig(request));
    }
}
