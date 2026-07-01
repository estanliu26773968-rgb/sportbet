package com.sportbet.admin.controller;

import com.sportbet.activity.domain.vo.RewardVO;
import com.sportbet.admin.domain.dto.AdminActivityQueryDTO;
import com.sportbet.admin.domain.dto.AdminActivityUpdateDTO;
import com.sportbet.admin.domain.dto.AdminOrderQueryDTO;
import com.sportbet.admin.domain.dto.AdminRewardReissueDTO;
import com.sportbet.admin.domain.vo.AdminActionResultVO;
import com.sportbet.admin.domain.vo.AdminActivityDetailVO;
import com.sportbet.admin.domain.vo.AdminActivityRecordVO;
import com.sportbet.admin.domain.vo.AdminCheckInRecordVO;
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

import java.util.List;
import java.util.Map;

@Tag(name = "Admin", description = "平台运营后台")
@RestController
@RequestMapping("/api/admin/activity")
public class AdminActivityController {

    private final AdminService adminService;

    public AdminActivityController(AdminService adminService) {
        this.adminService = adminService;
    }

    @Operation(summary = "活动列表")
    @GetMapping("/list")
    @PreAuthorize(AdminSecurityExpressions.READ)
    public Result<List<Map<String, Object>>> list() {
        return Result.success(adminService.listActivities());
    }

    @Operation(summary = "活动奖励记录")
    @GetMapping("/reward")
    @PreAuthorize(AdminSecurityExpressions.READ)
    public Result<PageResult<RewardVO>> reward(AdminOrderQueryDTO query) {
        return Result.success(adminService.listActivityRewards(query));
    }

    @Operation(summary = "人工补发活动奖励")
    @PostMapping("/reward/reissue")
    @PreAuthorize(AdminSecurityExpressions.ADMIN_ONLY)
    public Result<AdminActionResultVO> reissue(@Valid @RequestBody AdminRewardReissueDTO request) {
        return Result.success(adminService.reissueActivityReward(request));
    }

    @Operation(summary = "按类型查询活动配置")
    @GetMapping("/type/{activityType}")
    @PreAuthorize(AdminSecurityExpressions.READ)
    public Result<AdminActivityDetailVO> typeDetail(@PathVariable String activityType) {
        return Result.success(adminService.getAdminActivityByType(activityType));
    }

    @Operation(summary = "更新活动配置")
    @PostMapping("/update")
    @PreAuthorize(AdminSecurityExpressions.WRITE)
    public Result<AdminActionResultVO> update(@Valid @RequestBody AdminActivityUpdateDTO request) {
        return Result.success(adminService.updateAdminActivity(request));
    }

    @Operation(summary = "活动参与记录")
    @GetMapping("/record")
    @PreAuthorize(AdminSecurityExpressions.READ)
    public Result<PageResult<AdminActivityRecordVO>> record(AdminActivityQueryDTO query) {
        return Result.success(adminService.listAdminActivityRecords(query));
    }

    @Operation(summary = "签到记录")
    @GetMapping("/checkin")
    @PreAuthorize(AdminSecurityExpressions.READ)
    public Result<PageResult<AdminCheckInRecordVO>> checkin(AdminActivityQueryDTO query) {
        return Result.success(adminService.listAdminCheckInRecords(query));
    }
}
