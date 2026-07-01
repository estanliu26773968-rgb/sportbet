package com.sportbet.operation.controller;

import com.sportbet.common.result.PageResult;
import com.sportbet.common.result.Result;
import com.sportbet.operation.domain.dto.AccountChangeQueryDTO;
import com.sportbet.operation.domain.dto.ReferralRewardQueryDTO;
import com.sportbet.operation.domain.dto.RewardIssueQueryDTO;
import com.sportbet.operation.domain.dto.ThirdGameBetQueryDTO;
import com.sportbet.operation.domain.dto.UserActionQueryDTO;
import com.sportbet.operation.domain.vo.AccountChangeLogVO;
import com.sportbet.operation.domain.vo.ReferralRewardVO;
import com.sportbet.operation.domain.vo.RewardIssueVO;
import com.sportbet.operation.domain.vo.ThirdGameBetPageVO;
import com.sportbet.operation.domain.vo.UserActionLogVO;
import com.sportbet.operation.security.OperationSecurityExpressions;
import com.sportbet.operation.service.OperationAdminService;
import com.sportbet.user.domain.entity.User;
import com.sportbet.user.mapper.UserMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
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
import java.util.Map;

@Tag(name = "AdminOperation", description = "运营管理后台")
@RestController
@RequestMapping("/api/admin/operation")
public class AdminOperationController {

    private final OperationAdminService operationAdminService;
    private final UserMapper userMapper;

    public AdminOperationController(OperationAdminService operationAdminService, UserMapper userMapper) {
        this.operationAdminService = operationAdminService;
        this.userMapper = userMapper;
    }

    @Operation(summary = "账变列表")
    @GetMapping("/account-change/list")
    @PreAuthorize(OperationSecurityExpressions.READ)
    public Result<PageResult<AccountChangeLogVO>> accountChanges(AccountChangeQueryDTO query) {
        return Result.success(operationAdminService.listAccountChanges(query));
    }

    @Operation(summary = "账变导出Excel(CSV)")
    @GetMapping("/account-change/export")
    @PreAuthorize(OperationSecurityExpressions.READ)
    public ResponseEntity<byte[]> exportAccountChanges(AccountChangeQueryDTO query) {
        byte[] body = operationAdminService.exportAccountChanges(query);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=account-change.csv")
                .contentType(MediaType.parseMediaType("text/csv;charset=UTF-8"))
                .body(body);
    }

    @Operation(summary = "用户行为日志")
    @GetMapping("/user-action/list")
    @PreAuthorize(OperationSecurityExpressions.READ)
    public Result<PageResult<UserActionLogVO>> userActions(UserActionQueryDTO query) {
        return Result.success(operationAdminService.listUserActions(query));
    }

    @Operation(summary = "三方游戏注单")
    @GetMapping("/third-game/list")
    @PreAuthorize(OperationSecurityExpressions.READ)
    public Result<ThirdGameBetPageVO> thirdGameBets(ThirdGameBetQueryDTO query) {
        return Result.success(operationAdminService.listThirdGameBets(query));
    }

    @Operation(summary = "三方游戏注单导出")
    @GetMapping("/third-game/export")
    @PreAuthorize(OperationSecurityExpressions.READ)
    public ResponseEntity<byte[]> exportThirdGameBets(ThirdGameBetQueryDTO query,
                                                      @RequestParam(defaultValue = "csv") String format) {
        byte[] body = operationAdminService.exportThirdGameBets(query, format);
        String filename = "csv".equalsIgnoreCase(format) ? "third-game-bets.csv" : "third-game-bets.csv";
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=" + filename)
                .contentType(MediaType.parseMediaType("text/csv;charset=UTF-8"))
                .body(body);
    }

    @Operation(summary = "推荐鼓励金列表")
    @GetMapping("/referral-reward/list")
    @PreAuthorize(OperationSecurityExpressions.READ)
    public Result<PageResult<ReferralRewardVO>> referralRewards(ReferralRewardQueryDTO query) {
        return Result.success(operationAdminService.listReferralRewards(query));
    }

    @Operation(summary = "生成推荐鼓励金名单")
    @PostMapping("/referral-reward/generate")
    @PreAuthorize(OperationSecurityExpressions.WRITE)
    public Result<Map<String, Object>> generateReferral(@RequestBody Map<String, String> body) {
        int count = operationAdminService.generateReferralList(
                body.get("statMonth"), currentOperatorId(), currentOperatorName());
        return Result.success(Map.of("created", count));
    }

    @Operation(summary = "审核通过")
    @PostMapping("/referral-reward/approve")
    @PreAuthorize(OperationSecurityExpressions.WRITE)
    public Result<Void> approveReferral(@RequestBody Map<String, Long> body) {
        operationAdminService.auditReferralApprove(body.get("id"), currentOperatorId(), currentOperatorName());
        return Result.success();
    }

    @Operation(summary = "审核驳回")
    @PostMapping("/referral-reward/reject")
    @PreAuthorize(OperationSecurityExpressions.WRITE)
    public Result<Void> rejectReferral(@RequestBody Map<String, Object> body) {
        Long id = body.get("id") == null ? null : Long.valueOf(body.get("id").toString());
        String remark = body.get("remark") == null ? null : body.get("remark").toString();
        operationAdminService.auditReferralReject(id, currentOperatorId(), currentOperatorName(), remark);
        return Result.success();
    }

    @Operation(summary = "批量发放推荐鼓励金")
    @PostMapping("/referral-reward/batch-issue")
    @PreAuthorize(OperationSecurityExpressions.REWARD_ISSUE)
    public Result<Map<String, Object>> batchIssueReferral(@RequestBody Map<String, List<Long>> body) {
        int count = operationAdminService.batchIssueReferralRewards(
                body.get("ids"), currentOperatorId(), currentOperatorName());
        return Result.success(Map.of("issued", count));
    }

    @Operation(summary = "导出推荐鼓励金名单")
    @GetMapping("/referral-reward/export")
    @PreAuthorize(OperationSecurityExpressions.READ)
    public ResponseEntity<byte[]> exportReferral(ReferralRewardQueryDTO query) {
        byte[] body = operationAdminService.exportReferralRewards(query);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=referral-reward.csv")
                .contentType(MediaType.parseMediaType("text/csv;charset=UTF-8"))
                .body(body);
    }

    @Operation(summary = "奖励发放记录")
    @GetMapping("/reward-issue/list")
    @PreAuthorize(OperationSecurityExpressions.READ)
    public Result<PageResult<RewardIssueVO>> rewardIssues(RewardIssueQueryDTO query) {
        return Result.success(operationAdminService.listRewardIssues(query));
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
