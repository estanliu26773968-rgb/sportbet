package com.sportbet.risk.report.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.sportbet.common.result.Result;
import com.sportbet.common.util.SnowflakeIdGenerator;
import com.sportbet.risk.exposure.domain.entity.MarketExposureEntity;
import com.sportbet.risk.exposure.mapper.MarketExposureMapper;
import com.sportbet.risk.report.domain.entity.RiskExposureReportEntity;
import com.sportbet.risk.report.mapper.RiskExposureReportMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Tag(name = "AdminRiskReport", description = "风险报表")
@RestController
@RequestMapping("/api/admin/risk/report")
public class AdminRiskReportController {

    private final RiskExposureReportMapper reportMapper;
    private final MarketExposureMapper marketExposureMapper;
    private final JdbcTemplate jdbcTemplate;
    private final SnowflakeIdGenerator snowflakeIdGenerator;

    public AdminRiskReportController(RiskExposureReportMapper reportMapper,
                                     MarketExposureMapper marketExposureMapper,
                                     JdbcTemplate jdbcTemplate,
                                     SnowflakeIdGenerator snowflakeIdGenerator) {
        this.reportMapper = reportMapper;
        this.marketExposureMapper = marketExposureMapper;
        this.jdbcTemplate = jdbcTemplate;
        this.snowflakeIdGenerator = snowflakeIdGenerator;
    }

    @Operation(summary = "敞口报表")
    @GetMapping("/exposure")
    @PreAuthorize("hasRole('ADMIN') or hasRole('SUPER_ADMIN') or hasRole('RISK') or hasRole('FINANCE')")
    public Result<List<RiskExposureReportEntity>> exposureReport(
            @RequestParam(defaultValue = "TODAY") String period) {
        String periodType = mapPeriod(period);
        LocalDate reportDate = LocalDate.now();
        List<RiskExposureReportEntity> cached = reportMapper.selectList(new LambdaQueryWrapper<RiskExposureReportEntity>()
                .eq(RiskExposureReportEntity::getReportDate, reportDate)
                .eq(RiskExposureReportEntity::getPeriodType, periodType)
                .orderByDesc(RiskExposureReportEntity::getUtilizationRate)
                .last("LIMIT 500"));
        if (!cached.isEmpty()) {
            return Result.success(cached);
        }
        List<RiskExposureReportEntity> generated = generateSnapshot(reportDate, periodType, period);
        for (RiskExposureReportEntity row : generated) {
            reportMapper.insert(row);
        }
        return Result.success(generated);
    }

    private List<RiskExposureReportEntity> generateSnapshot(LocalDate reportDate, String periodType, String period) {
        LocalDateTime since = switch (period.toUpperCase()) {
            case "W7", "7D" -> LocalDateTime.now().minusDays(7);
            case "M30", "30D" -> LocalDateTime.now().minusDays(30);
            default -> LocalDateTime.now().toLocalDate().atStartOfDay();
        };
        List<RiskExposureReportEntity> rows = new ArrayList<>();
        for (MarketExposureEntity m : marketExposureMapper.selectList(new LambdaQueryWrapper<>())) {
            BigDecimal betAmount = queryBetAmount(m.getOddsId(), since);
            BigDecimal payout = queryPayout(m.getOddsId(), since);
            BigDecimal utilization = m.getMaxExposure().compareTo(BigDecimal.ZERO) > 0
                    ? m.getCurrentExposure().add(m.getReservedExposure())
                    .divide(m.getMaxExposure(), 4, RoundingMode.HALF_UP) : BigDecimal.ZERO;
            RiskExposureReportEntity e = new RiskExposureReportEntity();
            e.setId(snowflakeIdGenerator.nextId());
            e.setTenantId(m.getTenantId());
            e.setReportDate(reportDate);
            e.setDimensionType("MARKET");
            e.setDimensionId(String.valueOf(m.getOddsId()));
            e.setDimensionName(m.getMarketType() + "/" + m.getSelection());
            e.setBetAmount(betAmount);
            e.setPayoutAmount(payout);
            e.setCurrentExposure(m.getCurrentExposure());
            e.setMaxExposure(m.getMaxExposure());
            e.setReservedExposure(m.getReservedExposure());
            e.setUtilizationRate(utilization);
            e.setPeriodType(periodType);
            e.setCreatedAt(LocalDateTime.now());
            e.setUpdatedAt(LocalDateTime.now());
            rows.add(e);
        }
        return rows;
    }

    private BigDecimal queryBetAmount(Long oddsId, LocalDateTime since) {
        Map<String, Object> row = jdbcTemplate.queryForMap("""
                SELECT COALESCE(SUM(d.stake), 0) AS amt FROM bet_detail d
                JOIN bet_order o ON o.order_no = d.order_no
                WHERE d.odds_id = ? AND o.created_at >= ?
                """, oddsId, since);
        return new BigDecimal(row.get("amt").toString());
    }

    private BigDecimal queryPayout(Long oddsId, LocalDateTime since) {
        Map<String, Object> row = jdbcTemplate.queryForMap("""
                SELECT COALESCE(SUM(o.actual_win), 0) AS amt FROM bet_detail d
                JOIN bet_order o ON o.order_no = d.order_no
                WHERE d.odds_id = ? AND o.settled_at >= ? AND o.status = 2
                """, oddsId, since);
        return new BigDecimal(row.get("amt").toString());
    }

    private String mapPeriod(String period) {
        return switch (period.toUpperCase()) {
            case "W7", "7D" -> "W7";
            case "M30", "30D" -> "M30";
            default -> "DAY";
        };
    }
}
