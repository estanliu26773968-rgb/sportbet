package com.sportbet.operation.controller;

import com.sportbet.common.result.Result;
import com.sportbet.operation.domain.dto.PromotionRewardClaimDTO;
import com.sportbet.operation.domain.vo.PromotionRewardActivityVO;
import com.sportbet.operation.domain.vo.PromotionRewardConfigVO;
import com.sportbet.operation.domain.vo.PromotionRewardProgressVO;
import com.sportbet.operation.domain.vo.PromotionRewardRecordVO;
import com.sportbet.operation.service.PromotionRewardActivityService;
import com.sportbet.operation.service.PromotionRewardService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "PromotionReward", description = "推荐鼓励金")
@RestController
@RequestMapping("/api/promotion/reward")
public class PromotionRewardController {

    private final PromotionRewardService promotionRewardService;
    private final PromotionRewardActivityService activityService;

    public PromotionRewardController(PromotionRewardService promotionRewardService,
                                     PromotionRewardActivityService activityService) {
        this.promotionRewardService = promotionRewardService;
        this.activityService = activityService;
    }

    @Operation(summary = "获取进行中活动")
    @GetMapping("/activities")
    @PreAuthorize("hasRole('USER') or hasRole('AGENT_LEVEL_1') or hasRole('AGENT_LEVEL_2') or hasRole('ADMIN')")
    public Result<List<PromotionRewardActivityVO>> activities() {
        return Result.success(activityService.listActiveActivities());
    }

    @Operation(summary = "获取奖励档位配置")
    @GetMapping("/configs")
    @PreAuthorize("hasRole('USER') or hasRole('AGENT_LEVEL_1') or hasRole('AGENT_LEVEL_2') or hasRole('ADMIN')")
    public Result<List<PromotionRewardConfigVO>> configs(@RequestParam(required = false) Long activityId) {
        return Result.success(promotionRewardService.listActiveConfigs(activityId));
    }

    @Operation(summary = "获取用户完成进度")
    @GetMapping("/progress")
    @PreAuthorize("hasRole('USER') or hasRole('AGENT_LEVEL_1') or hasRole('AGENT_LEVEL_2') or hasRole('ADMIN')")
    public Result<List<PromotionRewardProgressVO>> progress(@RequestParam(required = false) Long activityId) {
        if (activityId != null) {
            return Result.success(List.of(promotionRewardService.getUserProgress(currentUserId(), activityId)));
        }
        return Result.success(promotionRewardService.listUserProgress(currentUserId()));
    }

    @Operation(summary = "已领取奖励记录")
    @GetMapping("/my-records")
    @PreAuthorize("hasRole('USER') or hasRole('AGENT_LEVEL_1') or hasRole('AGENT_LEVEL_2') or hasRole('ADMIN')")
    public Result<List<PromotionRewardRecordVO>> myRecords(@RequestParam(required = false) Long activityId) {
        return Result.success(promotionRewardService.listUserClaimedRecords(currentUserId(), activityId));
    }

    @Operation(summary = "领取奖励")
    @PostMapping("/claim")
    @PreAuthorize("hasRole('USER') or hasRole('AGENT_LEVEL_1') or hasRole('AGENT_LEVEL_2') or hasRole('ADMIN')")
    public Result<Void> claim(@RequestBody PromotionRewardClaimDTO dto) {
        promotionRewardService.claimReward(currentUserId(), dto);
        return Result.success();
    }

    private Long currentUserId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return Long.parseLong(authentication.getPrincipal().toString());
    }
}
