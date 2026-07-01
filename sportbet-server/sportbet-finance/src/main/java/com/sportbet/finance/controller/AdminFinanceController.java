package com.sportbet.finance.controller;

import com.sportbet.common.result.PageResult;
import com.sportbet.common.result.Result;
import com.sportbet.finance.domain.dto.FinanceAuditActionDTO;
import com.sportbet.finance.domain.dto.FinanceManualAdjustDTO;
import com.sportbet.finance.domain.dto.FinanceQueryDTO;
import com.sportbet.finance.domain.vo.*;
import com.sportbet.finance.security.FinanceSecurityExpressions;
import com.sportbet.finance.service.FinanceService;
import com.sportbet.user.domain.entity.User;
import com.sportbet.user.mapper.UserMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@Tag(name = "AdminFinance", description = "财务中心")
@RestController
@RequestMapping("/api/admin/finance")
public class AdminFinanceController {

    private final FinanceService financeService;
    private final UserMapper userMapper;

    public AdminFinanceController(FinanceService financeService, UserMapper userMapper) {
        this.financeService = financeService;
        this.userMapper = userMapper;
    }

    @Operation(summary = "财务仪表盘")
    @GetMapping("/dashboard")
    @PreAuthorize(FinanceSecurityExpressions.READ)
    public Result<FinanceDashboardVO> dashboard() {
        return Result.success(financeService.getDashboard());
    }

    @Operation(summary = "充值审核列表")
    @GetMapping("/recharge/list")
    @PreAuthorize(FinanceSecurityExpressions.READ)
    public Result<PageResult<FinanceRechargeAuditVO>> rechargeList(FinanceQueryDTO query) {
        return Result.success(financeService.listRechargeAudits(query));
    }

    @Operation(summary = "充值审核")
    @PostMapping("/recharge/{id}/audit")
    @PreAuthorize(FinanceSecurityExpressions.AUDIT)
    public Result<Void> auditRecharge(@PathVariable Long id, @RequestBody FinanceAuditActionDTO action) {
        Operator op = currentOperator();
        financeService.auditRecharge(id, action, op.id, op.name);
        return Result.success();
    }

    @Operation(summary = "提现审核列表")
    @GetMapping("/withdraw/list")
    @PreAuthorize(FinanceSecurityExpressions.READ)
    public Result<PageResult<FinanceWithdrawAuditVO>> withdrawList(FinanceQueryDTO query) {
        return Result.success(financeService.listWithdrawAudits(query));
    }

    @Operation(summary = "提现审核/打款")
    @PostMapping("/withdraw/{id}/audit")
    @PreAuthorize("(" + FinanceSecurityExpressions.AUDIT + " and #action.action != 'MARK_PAID') or (" + FinanceSecurityExpressions.PAYOUT + " and #action.action == 'MARK_PAID')")
    public Result<Void> auditWithdraw(@PathVariable Long id, @RequestBody FinanceAuditActionDTO action) {
        Operator op = currentOperator();
        financeService.auditWithdraw(id, action, op.id, op.name);
        return Result.success();
    }

    @Operation(summary = "人工加减款列表")
    @GetMapping("/adjust/list")
    @PreAuthorize(FinanceSecurityExpressions.READ)
    public Result<PageResult<FinanceManualAdjustVO>> adjustList(FinanceQueryDTO query) {
        return Result.success(financeService.listManualAdjusts(query));
    }

    @Operation(summary = "申请人工加减款")
    @PostMapping("/adjust/apply")
    @PreAuthorize(FinanceSecurityExpressions.ADJUST_APPLY)
    public Result<FinanceManualAdjustVO> applyAdjust(@RequestBody FinanceManualAdjustDTO dto) {
        Operator op = currentOperator();
        return Result.success(financeService.applyManualAdjust(dto, op.id, op.name));
    }

    @Operation(summary = "审批人工加减款")
    @PostMapping("/adjust/{id}/approve")
    @PreAuthorize(FinanceSecurityExpressions.ADJUST_APPROVE)
    public Result<Void> approveAdjust(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        Operator op = currentOperator();
        boolean approved = Boolean.TRUE.equals(body.get("approved"));
        String remark = body.get("remark") != null ? String.valueOf(body.get("remark")) : "";
        financeService.approveManualAdjust(id, approved, op.id, op.name, remark);
        return Result.success();
    }

    @Operation(summary = "三方转账记录")
    @GetMapping("/transfer/list")
    @PreAuthorize(FinanceSecurityExpressions.READ)
    public Result<PageResult<FinanceTransferVO>> transferList(FinanceQueryDTO query) {
        return Result.success(financeService.listTransfers(query));
    }

    @Operation(summary = "财务流水总账")
    @GetMapping("/ledger/list")
    @PreAuthorize(FinanceSecurityExpressions.READ)
    public Result<PageResult<Map<String, Object>>> ledgerList(FinanceQueryDTO query) {
        return Result.success(financeService.listLedgerSummary(query));
    }

    @Operation(summary = "财务日报")
    @GetMapping("/report/daily")
    @PreAuthorize(FinanceSecurityExpressions.READ)
    public Result<PageResult<FinanceDailyReportVO>> dailyReports(FinanceQueryDTO query) {
        return Result.success(financeService.listDailyReports(query));
    }

    @Operation(summary = "财务月报")
    @GetMapping("/report/monthly")
    @PreAuthorize(FinanceSecurityExpressions.READ)
    public Result<PageResult<FinanceMonthlyReportVO>> monthlyReports(FinanceQueryDTO query) {
        return Result.success(financeService.listMonthlyReports(query));
    }

    @Operation(summary = "风险资金监控")
    @GetMapping("/risk/list")
    @PreAuthorize(FinanceSecurityExpressions.READ)
    public Result<PageResult<FinanceRiskMonitorVO>> riskList(FinanceQueryDTO query) {
        return Result.success(financeService.listRiskMonitors(query));
    }

    @Operation(summary = "风险处理")
    @PostMapping("/risk/{id}/handle")
    @PreAuthorize(FinanceSecurityExpressions.RISK)
    public Result<Void> handleRisk(@PathVariable Long id, @RequestBody FinanceAuditActionDTO action) {
        Operator op = currentOperator();
        financeService.handleRisk(id, action, op.id, op.name);
        return Result.success();
    }

    private Operator currentOperator() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null) return new Operator(0L, "SYSTEM");
        String name = auth.getName();
        User user = userMapper.selectOne(new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<User>()
                .eq(User::getUsername, name).last("LIMIT 1"));
        if (user != null) return new Operator(user.getId(), user.getUsername());
        return new Operator(0L, name);
    }

    private record Operator(Long id, String name) {}
}
