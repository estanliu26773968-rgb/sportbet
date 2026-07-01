package com.sportbet.risk.controller;

import com.sportbet.common.result.Result;
import com.sportbet.risk.domain.dto.RiskEvaluateDTO;
import com.sportbet.risk.domain.vo.RiskEvaluateVO;
import com.sportbet.risk.service.RiskEngineService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "RiskEngine", description = "统一风控评分引擎")
@RestController
@RequestMapping("/api/admin/risk/engine")
public class RiskEngineController {

    private final RiskEngineService riskEngineService;

    public RiskEngineController(RiskEngineService riskEngineService) {
        this.riskEngineService = riskEngineService;
    }

    @Operation(summary = "风控评分评估")
    @PostMapping("/evaluate")
    @PreAuthorize("hasRole('ADMIN') or hasRole('SUPER_ADMIN') or hasRole('RISK') or hasRole('FINANCE')")
    public Result<RiskEvaluateVO> evaluate(@RequestBody RiskEvaluateDTO dto) {
        return Result.success(riskEngineService.evaluate(dto));
    }
}
