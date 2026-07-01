package com.sportbet.agent.commission.controller;

import com.sportbet.agent.commission.domain.dto.AgentCommissionAuditQueryDTO;
import com.sportbet.agent.commission.domain.dto.AgentCommissionConfigSaveDTO;
import com.sportbet.agent.commission.domain.dto.AgentLevelSaveDTO;
import com.sportbet.agent.commission.domain.vo.AgentCommissionAuditVO;
import com.sportbet.agent.commission.domain.vo.AgentCommissionConfigVO;
import com.sportbet.agent.commission.domain.vo.AgentCommissionRiskVO;
import com.sportbet.agent.commission.domain.vo.AgentLevelVO;
import com.sportbet.agent.commission.security.AgentCommissionSecurityExpressions;
import com.sportbet.agent.commission.service.AgentCommissionService;
import com.sportbet.common.result.PageResult;
import com.sportbet.common.result.Result;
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
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@Tag(name = "AdminAgentCommission", description = "代理佣金配置与审核")
@RestController
@RequestMapping("/api/admin/agent/commission")
public class AdminAgentCommissionController {

    private final AgentCommissionService commissionService;
    private final UserMapper userMapper;

    public AdminAgentCommissionController(AgentCommissionService commissionService, UserMapper userMapper) {
        this.commissionService = commissionService;
        this.userMapper = userMapper;
    }

    @Operation(summary = "代理等级列表")
    @GetMapping("/level/list")
    @PreAuthorize(AgentCommissionSecurityExpressions.READ)
    public Result<List<AgentLevelVO>> levels() {
        return Result.success(commissionService.listLevels());
    }

    @Operation(summary = "保存代理等级")
    @PostMapping("/level/save")
    @PreAuthorize(AgentCommissionSecurityExpressions.WRITE)
    public Result<AgentLevelVO> saveLevel(@RequestBody AgentLevelSaveDTO dto) {
        return Result.success(commissionService.saveLevel(dto));
    }

    @Operation(summary = "删除代理等级")
    @DeleteMapping("/level/{id}")
    @PreAuthorize(AgentCommissionSecurityExpressions.ADMIN_ONLY)
    public Result<Void> deleteLevel(@PathVariable Long id) {
        commissionService.deleteLevel(id);
        return Result.success();
    }

    @Operation(summary = "佣金全局配置")
    @GetMapping("/config")
    @PreAuthorize(AgentCommissionSecurityExpressions.READ)
    public Result<AgentCommissionConfigVO> config() {
        return Result.success(commissionService.getActiveConfig());
    }

    @Operation(summary = "保存佣金配置")
    @PostMapping("/config/save")
    @PreAuthorize(AgentCommissionSecurityExpressions.WRITE)
    public Result<AgentCommissionConfigVO> saveConfig(@RequestBody AgentCommissionConfigSaveDTO dto) {
        return Result.success(commissionService.saveConfig(dto));
    }

    @Operation(summary = "佣金审核列表")
    @GetMapping("/audit/list")
    @PreAuthorize(AgentCommissionSecurityExpressions.READ)
    public Result<PageResult<AgentCommissionAuditVO>> audits(AgentCommissionAuditQueryDTO query) {
        return Result.success(commissionService.listAudits(query));
    }

    @Operation(summary = "审核通过")
    @PostMapping("/audit/approve")
    @PreAuthorize(AgentCommissionSecurityExpressions.WRITE)
    public Result<Void> approve(@RequestBody Map<String, Long> body) {
        commissionService.approveAudit(body.get("id"), currentOperatorId(), currentOperatorName());
        return Result.success();
    }

    @Operation(summary = "审核拒绝")
    @PostMapping("/audit/reject")
    @PreAuthorize(AgentCommissionSecurityExpressions.WRITE)
    public Result<Void> reject(@RequestBody Map<String, Object> body) {
        Long id = body.get("id") == null ? null : Long.valueOf(body.get("id").toString());
        String remark = body.get("remark") == null ? null : body.get("remark").toString();
        commissionService.rejectAudit(id, currentOperatorId(), currentOperatorName(), remark);
        return Result.success();
    }

    @Operation(summary = "批量发放")
    @PostMapping("/audit/batch-issue")
    @PreAuthorize(AgentCommissionSecurityExpressions.ISSUE)
    public Result<Map<String, Object>> batchIssue(@RequestBody Map<String, List<Long>> body) {
        int count = commissionService.batchIssue(body.get("ids"), currentOperatorId(), currentOperatorName());
        return Result.success(Map.of("issued", count));
    }

    @Operation(summary = "风控列表")
    @GetMapping("/risk/list")
    @PreAuthorize(AgentCommissionSecurityExpressions.READ)
    public Result<PageResult<AgentCommissionRiskVO>> risks(AgentCommissionAuditQueryDTO query) {
        return Result.success(commissionService.listRisks(query));
    }

    @Operation(summary = "风控通过")
    @PostMapping("/risk/approve")
    @PreAuthorize(AgentCommissionSecurityExpressions.WRITE)
    public Result<Void> riskApprove(@RequestBody Map<String, Long> body) {
        commissionService.approveRisk(body.get("id"), currentOperatorId(), currentOperatorName());
        return Result.success();
    }

    @Operation(summary = "风控拒绝")
    @PostMapping("/risk/reject")
    @PreAuthorize(AgentCommissionSecurityExpressions.WRITE)
    public Result<Void> riskReject(@RequestBody Map<String, Object> body) {
        Long id = body.get("id") == null ? null : Long.valueOf(body.get("id").toString());
        String remark = body.get("remark") == null ? null : body.get("remark").toString();
        commissionService.rejectRisk(id, currentOperatorId(), currentOperatorName(), remark);
        return Result.success();
    }

    @Operation(summary = "风控拉黑")
    @PostMapping("/risk/blacklist")
    @PreAuthorize(AgentCommissionSecurityExpressions.WRITE)
    public Result<Void> riskBlacklist(@RequestBody Map<String, Object> body) {
        Long id = body.get("id") == null ? null : Long.valueOf(body.get("id").toString());
        String remark = body.get("remark") == null ? null : body.get("remark").toString();
        commissionService.blacklistRisk(id, currentOperatorId(), currentOperatorName(), remark);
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
