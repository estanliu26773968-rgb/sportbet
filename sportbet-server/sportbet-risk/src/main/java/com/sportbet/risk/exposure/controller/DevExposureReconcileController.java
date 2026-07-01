package com.sportbet.risk.exposure.controller;

import com.sportbet.common.result.Result;
import com.sportbet.risk.exposure.service.ExposureReconcileService;
import com.sportbet.risk.exposure.service.ProductionConsistencyService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;

@Tag(name = "DevExposure", description = "敞口对账（dev/test，无JWT）")
@RestController
@RequestMapping("/dev/risk/exposure")
@ConditionalOnProperty(name = "sportbet.sportsbook.simulator-enabled", havingValue = "true", matchIfMissing = true)
public class DevExposureReconcileController {

    private final ExposureReconcileService reconcileService;
    private final ProductionConsistencyService consistencyService;

    public DevExposureReconcileController(ExposureReconcileService reconcileService,
                                          ProductionConsistencyService consistencyService) {
        this.reconcileService = reconcileService;
        this.consistencyService = consistencyService;
    }

    @Operation(summary = "手动触发一致性校验 + Redis vs MySQL 敞口对账")
    @PostMapping("/reconcile")
    public Result<Map<String, Object>> reconcile(@RequestParam(defaultValue = "true") boolean autoFix) {
        ProductionConsistencyService.ConsistencyReport report = consistencyService.enforceInvariants(autoFix);
        int fixed = reconcileService.reconcileAllMarkets(autoFix);
        Map<String, Object> body = new HashMap<>();
        body.put("autoFixed", fixed);
        body.put("consistency", report);
        return Result.success(body);
    }
}
