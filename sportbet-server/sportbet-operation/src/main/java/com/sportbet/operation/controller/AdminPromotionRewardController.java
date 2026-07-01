package com.sportbet.operation.controller;

import com.sportbet.common.result.PageResult;
import com.sportbet.common.result.Result;
import com.sportbet.operation.domain.dto.PromotionRewardActivitySaveDTO;
import com.sportbet.operation.domain.dto.PromotionRewardConfigSaveDTO;
import com.sportbet.operation.domain.dto.PromotionRewardRecordQueryDTO;
import com.sportbet.operation.domain.dto.PromotionRewardRiskQueryDTO;
import com.sportbet.operation.domain.dto.PromotionRewardRiskRuleSaveDTO;
import com.sportbet.operation.domain.vo.PromotionRewardActivityVO;
import com.sportbet.operation.domain.vo.PromotionRewardConfigVO;
import com.sportbet.operation.domain.vo.PromotionRewardRecordVO;
import com.sportbet.operation.domain.vo.PromotionRewardRiskRecordVO;
import com.sportbet.operation.domain.vo.PromotionRewardRiskRuleVO;
import com.sportbet.operation.domain.vo.PromotionRewardStatsVO;
import com.sportbet.operation.security.OperationSecurityExpressions;
import com.sportbet.operation.service.PromotionRewardActivityService;
import com.sportbet.operation.service.PromotionRewardRiskService;
import com.sportbet.operation.service.PromotionRewardService;
import com.sportbet.user.domain.entity.User;
import com.sportbet.user.mapper.UserMapper;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@Tag(name = "AdminPromotionReward", description = "推荐鼓励金活动、配置与审核")
@RestController
@RequestMapping("/api/admin/promotion/reward")
public class AdminPromotionRewardController {

    private final PromotionRewardService promotionRewardService;
    private final PromotionRewardActivityService activityService;
    private final PromotionRewardRiskService riskService;
    private final UserMapper userMapper;

    public AdminPromotionRewardController(PromotionRewardService promotionRewardService,
                                          PromotionRewardActivityService activityService,
                                          PromotionRewardRiskService riskService,
                                          UserMapper userMapper) {
        this.promotionRewardService = promotionRewardService;
        this.activityService = activityService;
        this.riskService = riskService;
        this.userMapper = userMapper;
    }

    @Operation(summary = "活动模板列表")
    @GetMapping("/activity/list")
    @PreAuthorize(OperationSecurityExpressions.READ)
    public Result<List<PromotionRewardActivityVO>> activityList() {
        return Result.success(activityService.listAllActivities());
    }

    @Operation(summary = "活动模板详情")
    @GetMapping("/activity/{id}")
    @PreAuthorize(OperationSecurityExpressions.READ)
    public Result<PromotionRewardActivityVO> activityDetail(@PathVariable Long id) {
        return Result.success(activityService.getActivityDetail(id));
    }

    @Operation(summary = "保存活动模板")
    @PostMapping("/activity/save")
    @PreAuthorize(OperationSecurityExpressions.WRITE)
    public Result<PromotionRewardActivityVO> saveActivity(@RequestBody PromotionRewardActivitySaveDTO dto) {
        return Result.success(activityService.saveActivity(dto));
    }

    @Operation(summary = "删除活动模板")
    @DeleteMapping("/activity/{id}")
    @PreAuthorize(OperationSecurityExpressions.ADMIN_ONLY)
    public Result<Void> deleteActivity(@PathVariable Long id) {
        activityService.deleteActivity(id);
        return Result.success();
    }

    @Operation(summary = "奖励统计看板")
    @GetMapping("/stats")
    @PreAuthorize(OperationSecurityExpressions.READ)
    public Result<List<PromotionRewardStatsVO>> stats() {
        return Result.success(activityService.listActivityStats());
    }

    @Operation(summary = "档位配置列表")
    @GetMapping("/config/list")
    @PreAuthorize(OperationSecurityExpressions.READ)
    public Result<List<PromotionRewardConfigVO>> configList(@RequestParam(required = false) Long activityId) {
        return Result.success(promotionRewardService.listAllConfigs(activityId));
    }

    @Operation(summary = "保存档位配置")
    @PostMapping("/config/save")
    @PreAuthorize(OperationSecurityExpressions.WRITE)
    public Result<PromotionRewardConfigVO> saveConfig(@RequestBody PromotionRewardConfigSaveDTO dto) {
        return Result.success(promotionRewardService.saveConfig(dto));
    }

    @Operation(summary = "删除档位配置")
    @DeleteMapping("/config/{id}")
    @PreAuthorize(OperationSecurityExpressions.ADMIN_ONLY)
    public Result<Void> deleteConfig(@PathVariable Long id) {
        promotionRewardService.deleteConfig(id);
        return Result.success();
    }

    @Operation(summary = "审核列表")
    @GetMapping("/list")
    @PreAuthorize(OperationSecurityExpressions.READ)
    public Result<PageResult<PromotionRewardRecordVO>> list(PromotionRewardRecordQueryDTO query) {
        return Result.success(promotionRewardService.listRecords(query));
    }

    @Operation(summary = "审核通过")
    @PostMapping("/approve")
    @PreAuthorize(OperationSecurityExpressions.WRITE)
    public Result<Void> approve(@RequestBody Map<String, Long> body) {
        promotionRewardService.approveRecord(body.get("id"), currentOperatorId(), currentOperatorName());
        return Result.success();
    }

    @Operation(summary = "审核拒绝")
    @PostMapping("/reject")
    @PreAuthorize(OperationSecurityExpressions.WRITE)
    public Result<Void> reject(@RequestBody Map<String, Object> body) {
        Long id = body.get("id") == null ? null : Long.valueOf(body.get("id").toString());
        String remark = body.get("remark") == null ? null : body.get("remark").toString();
        promotionRewardService.rejectRecord(id, currentOperatorId(), currentOperatorName(), remark);
        return Result.success();
    }

    @Operation(summary = "批量发放")
    @PostMapping("/batch-issue")
    @PreAuthorize(OperationSecurityExpressions.REWARD_ISSUE)
    public Result<Map<String, Object>> batchIssue(@RequestBody Map<String, List<Long>> body) {
        int count = promotionRewardService.batchIssueRecords(body.get("ids"), currentOperatorId(), currentOperatorName());
        return Result.success(Map.of("issued", count));
    }

    @Operation(summary = "获取风控规则")
    @GetMapping("/risk/rule")
    @PreAuthorize(OperationSecurityExpressions.READ)
    public Result<PromotionRewardRiskRuleVO> riskRule(@RequestParam(required = false) Long activityId) {
        return Result.success(riskService.getRiskRule(activityId));
    }

    @Operation(summary = "保存风控规则")
    @PostMapping("/risk/rule/save")
    @PreAuthorize(OperationSecurityExpressions.WRITE)
    public Result<PromotionRewardRiskRuleVO> saveRiskRule(@RequestBody PromotionRewardRiskRuleSaveDTO dto) {
        return Result.success(riskService.saveRiskRule(dto));
    }

    @Operation(summary = "风控审核列表")
    @GetMapping("/risk/list")
    @PreAuthorize(OperationSecurityExpressions.READ)
    public Result<PageResult<PromotionRewardRiskRecordVO>> riskList(PromotionRewardRiskQueryDTO query) {
        return Result.success(riskService.listRiskRecords(query));
    }

    @Operation(summary = "风控通过")
    @PostMapping("/risk/approve")
    @PreAuthorize(OperationSecurityExpressions.WRITE)
    public Result<Void> riskApprove(@RequestBody Map<String, Long> body) {
        riskService.approveRisk(body.get("id"), currentOperatorId(), currentOperatorName());
        return Result.success();
    }

    @Operation(summary = "风控拒绝")
    @PostMapping("/risk/reject")
    @PreAuthorize(OperationSecurityExpressions.WRITE)
    public Result<Void> riskReject(@RequestBody Map<String, Object> body) {
        Long id = body.get("id") == null ? null : Long.valueOf(body.get("id").toString());
        String remark = body.get("remark") == null ? null : body.get("remark").toString();
        riskService.rejectRisk(id, currentOperatorId(), currentOperatorName(), remark);
        return Result.success();
    }

    @Operation(summary = "风控拉黑")
    @PostMapping("/risk/blacklist")
    @PreAuthorize(OperationSecurityExpressions.WRITE)
    public Result<Void> riskBlacklist(@RequestBody Map<String, Object> body) {
        Long id = body.get("id") == null ? null : Long.valueOf(body.get("id").toString());
        String remark = body.get("remark") == null ? null : body.get("remark").toString();
        riskService.blacklistRisk(id, currentOperatorId(), currentOperatorName(), remark);
        return Result.success();
    }

    private Long currentOperatorId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return Long.parseLong(authentication.getPrincipal().toString());
    }

    private String currentOperatorName() {
        User user = userMapper.selectById(currentOperatorId());
        return user == null ? "" : user.getUsername();
    }
}
