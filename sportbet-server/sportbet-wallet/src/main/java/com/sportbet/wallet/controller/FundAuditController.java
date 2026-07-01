package com.sportbet.wallet.controller;

import com.sportbet.common.result.Result;
import com.sportbet.wallet.support.FundAuditTraceService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@Tag(name = "FundAudit", description = "资金审计链路")
@RestController
@RequestMapping("/api/admin/audit")
public class FundAuditController {

    private final FundAuditTraceService fundAuditTraceService;

    public FundAuditController(FundAuditTraceService fundAuditTraceService) {
        this.fundAuditTraceService = fundAuditTraceService;
    }

    @Operation(summary = "资金审计链路查询 audit_trace(user_id, order_no)")
    @GetMapping("/trace")
    public Result<List<Map<String, Object>>> trace(@RequestParam Long userId, @RequestParam String orderNo) {
        return Result.success(fundAuditTraceService.trace(userId, orderNo));
    }
}
