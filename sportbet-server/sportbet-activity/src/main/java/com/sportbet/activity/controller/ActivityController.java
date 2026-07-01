package com.sportbet.activity.controller;

import com.sportbet.activity.domain.dto.ClaimRewardDTO;
import com.sportbet.activity.domain.dto.RewardQueryDTO;
import com.sportbet.activity.domain.dto.SignupDTO;
import com.sportbet.activity.domain.dto.TurnoverQueryDTO;
import com.sportbet.activity.domain.vo.ActivityVO;
import com.sportbet.activity.domain.vo.CheckInHistoryVO;
import com.sportbet.activity.domain.vo.CheckInVO;
import com.sportbet.activity.domain.vo.RewardVO;
import com.sportbet.activity.domain.vo.SignupVO;
import com.sportbet.activity.domain.vo.TurnoverVO;
import com.sportbet.activity.domain.vo.WithdrawCheckVO;
import com.sportbet.activity.service.ActivityService;
import com.sportbet.common.result.PageResult;
import com.sportbet.common.result.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "Activity", description = "平台运营活动")
@RestController
@RequestMapping("/api/activity")
public class ActivityController {

    private final ActivityService activityService;

    public ActivityController(ActivityService activityService) {
        this.activityService = activityService;
    }

    @Operation(summary = "活动列表")
    @GetMapping("/list")
    public Result<List<ActivityVO>> list() {
        return Result.success(activityService.listActivities(currentUserId()));
    }

    @Operation(summary = "活动报名")
    @PostMapping("/signup")
    public Result<SignupVO> signup(@Valid @RequestBody SignupDTO request) {
        return Result.success(activityService.signup(currentUserId(), request));
    }

    @Operation(summary = "每日签到")
    @PostMapping("/checkin")
    public Result<CheckInVO> checkIn() {
        return Result.success(activityService.checkIn(currentUserId()));
    }

    @Operation(summary = "签到历史")
    @GetMapping("/checkin/history")
    public Result<List<CheckInHistoryVO>> checkInHistory() {
        return Result.success(activityService.checkInHistory(currentUserId()));
    }

    @Operation(summary = "流水统计")
    @GetMapping("/turnover")
    public Result<TurnoverVO> turnover(TurnoverQueryDTO query) {
        return Result.success(activityService.getTurnover(currentUserId(), query));
    }

    @Operation(summary = "领取奖励")
    @PostMapping("/reward/claim")
    public Result<RewardVO> claimReward(@Valid @RequestBody ClaimRewardDTO request) {
        return Result.success(activityService.claimReward(currentUserId(), request));
    }

    @Operation(summary = "奖励历史")
    @GetMapping("/reward/history")
    public Result<PageResult<RewardVO>> rewardHistory(RewardQueryDTO query) {
        return Result.success(activityService.rewardHistory(currentUserId(), query));
    }

    @Operation(summary = "提款审核条件")
    @GetMapping("/withdraw/check")
    public Result<WithdrawCheckVO> withdrawCheck() {
        return Result.success(activityService.withdrawCheck(currentUserId()));
    }

    private Long currentUserId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return Long.parseLong(authentication.getPrincipal().toString());
    }
}
