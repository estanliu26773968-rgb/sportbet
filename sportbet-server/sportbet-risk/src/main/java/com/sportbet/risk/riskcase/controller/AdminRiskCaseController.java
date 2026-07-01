package com.sportbet.risk.riskcase.controller;

import com.sportbet.common.result.PageResult;
import com.sportbet.common.result.Result;
import com.sportbet.risk.riskcase.domain.dto.RiskCaseQueryDTO;
import com.sportbet.risk.riskcase.domain.dto.RiskCaseReviewDTO;
import com.sportbet.risk.riskcase.domain.entity.RiskCaseEntity;
import com.sportbet.risk.riskcase.service.RiskCaseService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "AdminRiskCase", description = "风险审核案件")
@RestController
@RequestMapping("/api/admin/risk/case")
public class AdminRiskCaseController {

    private final RiskCaseService riskCaseService;

    public AdminRiskCaseController(RiskCaseService riskCaseService) {
        this.riskCaseService = riskCaseService;
    }

    @Operation(summary = "风险案件列表")
    @GetMapping("/list")
    @PreAuthorize("hasRole('ADMIN') or hasRole('SUPER_ADMIN') or hasRole('RISK') or hasRole('FINANCE')")
    public Result<PageResult<RiskCaseEntity>> list(RiskCaseQueryDTO query) {
        return Result.success(riskCaseService.listCases(query));
    }

    @Operation(summary = "审核风险案件")
    @PostMapping("/review")
    @PreAuthorize("hasRole('ADMIN') or hasRole('SUPER_ADMIN') or hasRole('RISK')")
    public Result<RiskCaseEntity> review(@RequestBody RiskCaseReviewDTO dto) {
        return Result.success(riskCaseService.reviewCase(dto));
    }
}
