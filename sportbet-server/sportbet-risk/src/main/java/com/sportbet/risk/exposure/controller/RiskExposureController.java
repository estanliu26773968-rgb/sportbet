package com.sportbet.risk.exposure.controller;

import com.sportbet.common.result.Result;
import com.sportbet.risk.exposure.domain.dto.ExposureCheckRequest;
import com.sportbet.risk.exposure.domain.vo.ExposureCheckResult;
import com.sportbet.risk.exposure.domain.vo.ExposureReserveResult;
import com.sportbet.risk.exposure.service.RiskExposureService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "RiskExposure", description = "市场级敞口限额（内部/运维）")
@RestController
@RequestMapping("/api/risk/exposure")
@PreAuthorize("hasRole('ADMIN') or hasRole('OPERATOR')")
public class RiskExposureController {

    private final RiskExposureService riskExposureService;

    public RiskExposureController(RiskExposureService riskExposureService) {
        this.riskExposureService = riskExposureService;
    }

    @Operation(summary = "只读校验敞口")
    @PostMapping("/check")
    public Result<ExposureCheckResult> check(@Valid @RequestBody ExposureCheckRequest request) {
        return Result.success(riskExposureService.checkExposure(request));
    }

    @Operation(summary = "预占敞口（一般由下单 Service 内部调用）")
    @PostMapping("/reserve")
    public Result<ExposureReserveResult> reserve(@Valid @RequestBody ExposureCheckRequest request) {
        return Result.success(riskExposureService.reserveExposure(request));
    }

    @Operation(summary = "提交敞口（冻结成功后）")
    @PostMapping("/commit")
    public Result<Void> commit(@RequestParam String bizOrderNo) {
        riskExposureService.commitExposure(bizOrderNo);
        return Result.success();
    }

    @Operation(summary = "释放敞口")
    @PostMapping("/release")
    public Result<Void> release(@RequestParam String reservationNo,
                                @RequestParam(required = false) String reason) {
        riskExposureService.releaseExposure(reservationNo, reason != null ? reason : "MANUAL");
        return Result.success();
    }

    @Operation(summary = "查询盘口敞口（占位，P1 实现）")
    @GetMapping("/market/{oddsId}")
    public Result<String> marketSnapshot(@PathVariable Long oddsId) {
        return Result.success("P1: load market_exposure by oddsId=" + oddsId);
    }
}
