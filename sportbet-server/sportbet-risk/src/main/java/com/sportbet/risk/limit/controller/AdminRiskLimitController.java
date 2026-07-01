package com.sportbet.risk.limit.controller;

import com.sportbet.common.result.Result;
import com.sportbet.risk.limit.domain.dto.LimitCheckRequest;
import com.sportbet.risk.limit.domain.dto.LimitCheckResult;
import com.sportbet.risk.limit.domain.entity.LeagueLimitConfigEntity;
import com.sportbet.risk.limit.domain.entity.MarketLimitConfigEntity;
import com.sportbet.risk.limit.domain.entity.MatchLimitConfigEntity;
import com.sportbet.risk.limit.domain.entity.UserLimitConfigEntity;
import com.sportbet.risk.limit.domain.entity.VipTierLimitConfigEntity;
import com.sportbet.risk.limit.service.LimitConfigAdminService;
import com.sportbet.risk.limit.service.LimitEngineService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "AdminRiskLimit", description = "风控限额配置与校验")
@RestController
@RequestMapping("/api/admin/risk/limit")
public class AdminRiskLimitController {

    private final LimitEngineService limitEngineService;
    private final LimitConfigAdminService limitConfigAdminService;

    public AdminRiskLimitController(LimitEngineService limitEngineService,
                                    LimitConfigAdminService limitConfigAdminService) {
        this.limitEngineService = limitEngineService;
        this.limitConfigAdminService = limitConfigAdminService;
    }

    @Operation(summary = "投注前限额校验")
    @PostMapping("/check")
    @PreAuthorize("hasRole('ADMIN') or hasRole('SUPER_ADMIN') or hasRole('RISK') or hasRole('FINANCE')")
    public Result<LimitCheckResult> check(@RequestBody LimitCheckRequest request) {
        return Result.success(limitEngineService.checkBetLimits(request));
    }

    @Operation(summary = "用户限额列表")
    @GetMapping("/user/list")
    @PreAuthorize("hasRole('ADMIN') or hasRole('SUPER_ADMIN') or hasRole('RISK') or hasRole('FINANCE')")
    public Result<List<UserLimitConfigEntity>> listUserLimits(
            @RequestParam(required = false) Long userId,
            @RequestParam(required = false) String currency) {
        return Result.success(limitConfigAdminService.listUserLimits(userId, currency));
    }

    @Operation(summary = "保存用户限额")
    @PostMapping("/user/save")
    @PreAuthorize("hasRole('ADMIN') or hasRole('SUPER_ADMIN') or hasRole('RISK')")
    public Result<UserLimitConfigEntity> saveUserLimit(@RequestBody UserLimitConfigEntity entity) {
        return Result.success(limitConfigAdminService.saveUserLimit(entity));
    }

    @Operation(summary = "删除用户限额")
    @DeleteMapping("/user/{id}")
    @PreAuthorize("hasRole('ADMIN') or hasRole('SUPER_ADMIN') or hasRole('RISK')")
    public Result<Void> deleteUserLimit(@PathVariable Long id) {
        limitConfigAdminService.deleteUserLimit(id);
        return Result.success();
    }

    @Operation(summary = "赛事限额列表")
    @GetMapping("/match/list")
    @PreAuthorize("hasRole('ADMIN') or hasRole('SUPER_ADMIN') or hasRole('RISK') or hasRole('FINANCE')")
    public Result<List<MatchLimitConfigEntity>> listMatchLimits(@RequestParam(required = false) Long matchId) {
        return Result.success(limitConfigAdminService.listMatchLimits(matchId));
    }

    @Operation(summary = "保存赛事限额")
    @PostMapping("/match/save")
    @PreAuthorize("hasRole('ADMIN') or hasRole('SUPER_ADMIN') or hasRole('RISK')")
    public Result<MatchLimitConfigEntity> saveMatchLimit(@RequestBody MatchLimitConfigEntity entity) {
        return Result.success(limitConfigAdminService.saveMatchLimit(entity));
    }

    @Operation(summary = "删除赛事限额")
    @DeleteMapping("/match/{id}")
    @PreAuthorize("hasRole('ADMIN') or hasRole('SUPER_ADMIN') or hasRole('RISK')")
    public Result<Void> deleteMatchLimit(@PathVariable Long id) {
        limitConfigAdminService.deleteMatchLimit(id);
        return Result.success();
    }

    @Operation(summary = "盘口限额列表")
    @GetMapping("/market/list")
    @PreAuthorize("hasRole('ADMIN') or hasRole('SUPER_ADMIN') or hasRole('RISK') or hasRole('FINANCE')")
    public Result<List<MarketLimitConfigEntity>> listMarketLimits(@RequestParam(required = false) Long oddsId) {
        return Result.success(limitConfigAdminService.listMarketLimits(oddsId));
    }

    @Operation(summary = "保存盘口限额")
    @PostMapping("/market/save")
    @PreAuthorize("hasRole('ADMIN') or hasRole('SUPER_ADMIN') or hasRole('RISK')")
    public Result<MarketLimitConfigEntity> saveMarketLimit(@RequestBody MarketLimitConfigEntity entity) {
        return Result.success(limitConfigAdminService.saveMarketLimit(entity));
    }

    @Operation(summary = "删除盘口限额")
    @DeleteMapping("/market/{id}")
    @PreAuthorize("hasRole('ADMIN') or hasRole('SUPER_ADMIN') or hasRole('RISK')")
    public Result<Void> deleteMarketLimit(@PathVariable Long id) {
        limitConfigAdminService.deleteMarketLimit(id);
        return Result.success();
    }

    @Operation(summary = "联赛限额列表")
    @GetMapping("/league/list")
    @PreAuthorize("hasRole('ADMIN') or hasRole('SUPER_ADMIN') or hasRole('RISK') or hasRole('FINANCE')")
    public Result<List<LeagueLimitConfigEntity>> listLeagueLimits(@RequestParam(required = false) Long leagueId) {
        return Result.success(limitConfigAdminService.listLeagueLimits(leagueId));
    }

    @Operation(summary = "保存联赛限额")
    @PostMapping("/league/save")
    @PreAuthorize("hasRole('ADMIN') or hasRole('SUPER_ADMIN') or hasRole('RISK')")
    public Result<LeagueLimitConfigEntity> saveLeagueLimit(@RequestBody LeagueLimitConfigEntity entity) {
        return Result.success(limitConfigAdminService.saveLeagueLimit(entity));
    }

    @Operation(summary = "删除联赛限额")
    @DeleteMapping("/league/{id}")
    @PreAuthorize("hasRole('ADMIN') or hasRole('SUPER_ADMIN') or hasRole('RISK')")
    public Result<Void> deleteLeagueLimit(@PathVariable Long id) {
        limitConfigAdminService.deleteLeagueLimit(id);
        return Result.success();
    }

    @Operation(summary = "VIP等级默认限额列表")
    @GetMapping("/vip-tier/list")
    @PreAuthorize("hasRole('ADMIN') or hasRole('SUPER_ADMIN') or hasRole('RISK') or hasRole('FINANCE')")
    public Result<List<VipTierLimitConfigEntity>> listVipTierLimits(
            @RequestParam(required = false) String vipTier) {
        return Result.success(limitConfigAdminService.listVipTierLimits(vipTier));
    }

    @Operation(summary = "保存VIP等级默认限额")
    @PostMapping("/vip-tier/save")
    @PreAuthorize("hasRole('ADMIN') or hasRole('SUPER_ADMIN') or hasRole('RISK')")
    public Result<VipTierLimitConfigEntity> saveVipTierLimit(@RequestBody VipTierLimitConfigEntity entity) {
        return Result.success(limitConfigAdminService.saveVipTierLimit(entity));
    }

    @Operation(summary = "删除VIP等级默认限额")
    @DeleteMapping("/vip-tier/{id}")
    @PreAuthorize("hasRole('ADMIN') or hasRole('SUPER_ADMIN') or hasRole('RISK')")
    public Result<Void> deleteVipTierLimit(@PathVariable Long id) {
        limitConfigAdminService.deleteVipTierLimit(id);
        return Result.success();
    }
}
