package com.sportbet.risk.exposure.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sportbet.common.result.PageResult;
import com.sportbet.common.result.Result;
import com.sportbet.risk.exposure.domain.entity.ExposureReservationEntity;
import com.sportbet.risk.exposure.domain.entity.MarketExposureEntity;
import com.sportbet.risk.exposure.mapper.ExposureReservationMapper;
import com.sportbet.risk.exposure.mapper.MarketExposureMapper;
import com.sportbet.risk.exposure.service.ExposureReconcileService;
import com.sportbet.risk.exposure.support.ExposureRedisExecutor;
import com.sportbet.risk.exposure.support.ExposureRedisScript;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Tag(name = "AdminRiskExposure", description = "Exposure 运营监控")
@RestController
@RequestMapping("/api/admin/risk/exposure")
public class AdminRiskExposureController {

    private final MarketExposureMapper marketExposureMapper;
    private final ExposureReservationMapper reservationMapper;
    private final ExposureRedisExecutor redisExecutor;
    private final ExposureReconcileService reconcileService;

    public AdminRiskExposureController(MarketExposureMapper marketExposureMapper,
                                       ExposureReservationMapper reservationMapper,
                                       ExposureRedisExecutor redisExecutor,
                                       ExposureReconcileService reconcileService) {
        this.marketExposureMapper = marketExposureMapper;
        this.reservationMapper = reservationMapper;
        this.redisExecutor = redisExecutor;
        this.reconcileService = reconcileService;
    }

    @Operation(summary = "盘口敞口监控列表")
    @GetMapping("/markets")
    @PreAuthorize("hasRole('ADMIN') or hasRole('SUPER_ADMIN') or hasRole('RISK') or hasRole('FINANCE')")
    public Result<List<Map<String, Object>>> listMarkets(@RequestParam(required = false) Long oddsId) {
        LambdaQueryWrapper<MarketExposureEntity> qw = new LambdaQueryWrapper<>();
        if (oddsId != null) {
            qw.eq(MarketExposureEntity::getOddsId, oddsId);
        }
        qw.orderByDesc(MarketExposureEntity::getUpdatedAt).last("LIMIT 200");
        List<Map<String, Object>> rows = new ArrayList<>();
        for (MarketExposureEntity m : marketExposureMapper.selectList(qw)) {
            String redisKey = ExposureRedisScript.marketKey(m.getTenantId(), m.getOddsId());
            ExposureRedisExecutor.ExposureHashSnapshot snap = redisExecutor.readHash(redisKey);
            BigDecimal utilization = m.getMaxExposure().compareTo(BigDecimal.ZERO) > 0
                    ? m.getCurrentExposure().add(m.getReservedExposure())
                    .divide(m.getMaxExposure(), 4, RoundingMode.HALF_UP)
                    : BigDecimal.ZERO;
            Map<String, Object> row = new HashMap<>();
            row.put("oddsId", m.getOddsId());
            row.put("matchId", m.getMatchId());
            row.put("marketType", m.getMarketType());
            row.put("selection", m.getSelection());
            row.put("maxExposure", m.getMaxExposure());
            row.put("currentExposure", m.getCurrentExposure());
            row.put("reservedExposure", m.getReservedExposure());
            row.put("utilization", utilization);
            row.put("redisCurrent", snap != null ? snap.current() : null);
            row.put("redisReserved", snap != null ? snap.reserved() : null);
            rows.add(row);
        }
        return Result.success(rows);
    }

    @Operation(summary = "敞口预占记录")
    @GetMapping("/reservations")
    @PreAuthorize("hasRole('ADMIN') or hasRole('SUPER_ADMIN') or hasRole('RISK') or hasRole('FINANCE')")
    public Result<PageResult<ExposureReservationEntity>> listReservations(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int pageSize,
            @RequestParam(required = false) String state,
            @RequestParam(required = false) Long userId) {
        LambdaQueryWrapper<ExposureReservationEntity> qw = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(state)) {
            qw.eq(ExposureReservationEntity::getState, state);
        }
        if (userId != null) {
            qw.eq(ExposureReservationEntity::getUserId, userId);
        }
        qw.orderByDesc(ExposureReservationEntity::getCreatedAt);
        Page<ExposureReservationEntity> p = reservationMapper.selectPage(new Page<>(page, pageSize), qw);
        return Result.success(PageResult.of(p.getTotal(), p.getRecords()));
    }

    @Operation(summary = "手动触发 Redis vs MySQL 敞口对账")
    @PostMapping("/reconcile")
    @PreAuthorize("hasRole('ADMIN') or hasRole('SUPER_ADMIN') or hasRole('RISK')")
    public Result<Map<String, Object>> reconcile(@RequestParam(defaultValue = "true") boolean autoFix) {
        int fixed = reconcileService.reconcileAllMarkets(autoFix);
        Map<String, Object> body = new HashMap<>();
        body.put("autoFixed", fixed);
        return Result.success(body);
    }
}
