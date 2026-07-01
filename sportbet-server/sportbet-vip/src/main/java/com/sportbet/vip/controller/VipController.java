package com.sportbet.vip.controller;

import com.sportbet.common.result.PageResult;
import com.sportbet.common.result.Result;
import com.sportbet.vip.domain.dto.VipPageQueryDTO;
import com.sportbet.vip.domain.dto.VipReceiveRewardDTO;
import com.sportbet.vip.domain.vo.VipCenterVO;
import com.sportbet.vip.domain.vo.VipGrowthRecordVO;
import com.sportbet.vip.domain.vo.VipInfoVO;
import com.sportbet.vip.domain.vo.VipLevelDetailVO;
import com.sportbet.vip.domain.vo.VipRewardRecordVO;
import com.sportbet.vip.service.VipService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "Vip", description = "VIP会员中心")
@RestController
@RequestMapping("/api/vip")
public class VipController {

    private final VipService vipService;

    public VipController(VipService vipService) {
        this.vipService = vipService;
    }

    @Operation(summary = "VIP中心概览")
    @GetMapping("/center")
    @PreAuthorize("hasRole('USER') or hasRole('ADMIN') or hasRole('OPERATOR')")
    public Result<VipCenterVO> center() {
        return Result.success(vipService.getCenter(currentUserId()));
    }

    @Operation(summary = "VIP会员信息")
    @GetMapping("/info")
    @PreAuthorize("hasRole('USER') or hasRole('ADMIN') or hasRole('OPERATOR')")
    public Result<VipInfoVO> info() {
        return Result.success(vipService.getInfo(currentUserId()));
    }

    @Operation(summary = "VIP等级配置列表")
    @GetMapping("/levels")
    @PreAuthorize("hasRole('USER') or hasRole('ADMIN') or hasRole('OPERATOR')")
    public Result<List<VipLevelDetailVO>> levels() {
        return Result.success(vipService.listLevelDetails());
    }

    @Operation(summary = "成长值记录")
    @GetMapping("/growth-record")
    @PreAuthorize("hasRole('USER') or hasRole('ADMIN') or hasRole('OPERATOR')")
    public Result<PageResult<VipGrowthRecordVO>> growthRecord(VipPageQueryDTO query) {
        return Result.success(vipService.listUserGrowthRecords(currentUserId(), query));
    }

    @Operation(summary = "奖励记录")
    @GetMapping("/reward-record")
    @PreAuthorize("hasRole('USER') or hasRole('ADMIN') or hasRole('OPERATOR')")
    public Result<PageResult<VipRewardRecordVO>> rewardRecord(VipPageQueryDTO query) {
        return Result.success(vipService.listUserRewardRecords(currentUserId(), query));
    }

    @Operation(summary = "返水记录")
    @GetMapping("/rebate-record")
    @PreAuthorize("hasRole('USER') or hasRole('ADMIN') or hasRole('OPERATOR')")
    public Result<PageResult<VipRewardRecordVO>> rebateRecord(VipPageQueryDTO query) {
        return Result.success(vipService.listUserRebateRecords(currentUserId(), query));
    }

    @Operation(summary = "领取晋级/活动礼金")
    @PostMapping("/receive-reward")
    @PreAuthorize("hasRole('USER') or hasRole('ADMIN') or hasRole('OPERATOR')")
    public Result<Void> receiveReward(@Valid @RequestBody VipReceiveRewardDTO request) {
        vipService.receiveReward(currentUserId(), request.getRecordId());
        return Result.success();
    }

    @Operation(summary = "领取VIP礼金")
    @PostMapping("/reward/{recordId}/claim")
    @PreAuthorize("hasRole('USER') or hasRole('ADMIN') or hasRole('OPERATOR')")
    public Result<Void> claim(@PathVariable Long recordId) {
        vipService.claimReward(currentUserId(), recordId);
        return Result.success();
    }

    private Long currentUserId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return Long.parseLong(authentication.getPrincipal().toString());
    }
}
