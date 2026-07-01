package com.sportbet.vip.controller;

import com.sportbet.common.result.PageResult;
import com.sportbet.common.result.Result;
import com.sportbet.user.domain.entity.User;
import com.sportbet.user.mapper.UserMapper;
import com.sportbet.vip.domain.dto.VipGrowthConfigSaveDTO;
import com.sportbet.vip.domain.dto.VipLevelSaveDTO;
import com.sportbet.vip.domain.dto.VipRewardQueryDTO;
import com.sportbet.vip.domain.dto.VipRiskQueryDTO;
import com.sportbet.vip.domain.vo.VipGrowthConfigVO;
import com.sportbet.vip.domain.vo.VipLevelVO;
import com.sportbet.vip.domain.vo.VipRewardRecordVO;
import com.sportbet.vip.domain.vo.VipRiskRecordVO;
import com.sportbet.vip.security.VipSecurityExpressions;
import com.sportbet.vip.service.VipService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@Tag(name = "AdminVip", description = "VIP配置与审核")
@RestController
@RequestMapping("/api/admin/vip")
public class AdminVipController {

    private final VipService vipService;
    private final UserMapper userMapper;

    public AdminVipController(VipService vipService, UserMapper userMapper) {
        this.vipService = vipService;
        this.userMapper = userMapper;
    }

    @Operation(summary = "VIP等级列表")
    @GetMapping("/level/list")
    @PreAuthorize(VipSecurityExpressions.READ)
    public Result<List<VipLevelVO>> levels() {
        return Result.success(vipService.listLevels());
    }

    @Operation(summary = "保存VIP等级")
    @PostMapping("/level/save")
    @PreAuthorize(VipSecurityExpressions.WRITE)
    public Result<VipLevelVO> saveLevel(@RequestBody VipLevelSaveDTO dto) {
        return Result.success(vipService.saveLevel(dto));
    }

    @Operation(summary = "停用VIP等级")
    @DeleteMapping("/level/{id}")
    @PreAuthorize(VipSecurityExpressions.ADMIN_ONLY)
    public Result<Void> deleteLevel(@PathVariable Long id) {
        vipService.deleteLevel(id);
        return Result.success();
    }

    @Operation(summary = "成长值规则列表")
    @GetMapping("/growth/config/list")
    @PreAuthorize(VipSecurityExpressions.READ)
    public Result<List<VipGrowthConfigVO>> growthConfigs() {
        return Result.success(vipService.listGrowthConfigs());
    }

    @Operation(summary = "保存成长值规则")
    @PostMapping("/growth/config/save")
    @PreAuthorize(VipSecurityExpressions.WRITE)
    public Result<VipGrowthConfigVO> saveGrowthConfig(@RequestBody VipGrowthConfigSaveDTO dto) {
        return Result.success(vipService.saveGrowthConfig(dto));
    }

    @Operation(summary = "礼金记录列表")
    @GetMapping("/reward/list")
    @PreAuthorize(VipSecurityExpressions.READ)
    public Result<PageResult<VipRewardRecordVO>> rewardList(VipRewardQueryDTO query) {
        return Result.success(vipService.listRewardRecords(query));
    }

    @Operation(summary = "发放礼金")
    @PostMapping("/reward/{id}/issue")
    @PreAuthorize(VipSecurityExpressions.ISSUE)
    public Result<Void> issueReward(@PathVariable Long id) {
        Operator op = currentOperator();
        vipService.issueReward(id, op.id, op.name);
        return Result.success();
    }

    @Operation(summary = "拒绝礼金")
    @PostMapping("/reward/{id}/reject")
    @PreAuthorize(VipSecurityExpressions.ISSUE)
    public Result<Void> rejectReward(@PathVariable Long id, @RequestBody(required = false) Map<String, String> body) {
        vipService.rejectReward(id, body != null ? body.get("remark") : null);
        return Result.success();
    }

    @Operation(summary = "风控记录列表")
    @GetMapping("/risk/list")
    @PreAuthorize(VipSecurityExpressions.READ)
    public Result<PageResult<VipRiskRecordVO>> riskList(VipRiskQueryDTO query) {
        return Result.success(vipService.listRiskRecords(query));
    }

    @Operation(summary = "风控审核")
    @PostMapping("/risk/{id}/review")
    @PreAuthorize(VipSecurityExpressions.ISSUE)
    public Result<Void> reviewRisk(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        Operator op = currentOperator();
        boolean approved = Boolean.TRUE.equals(body.get("approved"));
        String remark = body.get("remark") != null ? String.valueOf(body.get("remark")) : "";
        vipService.reviewRisk(id, approved, op.id, op.name, remark);
        return Result.success();
    }

    private Operator currentOperator() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null) {
            return new Operator(0L, "SYSTEM");
        }
        String name = auth.getName();
        User user = userMapper.selectOne(new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<User>()
                .eq(User::getUsername, name).last("LIMIT 1"));
        if (user != null) {
            return new Operator(user.getId(), user.getUsername());
        }
        return new Operator(0L, name);
    }

    private record Operator(Long id, String name) {
    }
}
