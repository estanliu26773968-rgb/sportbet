package com.sportbet.risk.metrics;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.sportbet.risk.exposure.domain.entity.MarketExposureEntity;
import com.sportbet.risk.exposure.domain.entity.UserExposureEntity;
import com.sportbet.risk.exposure.mapper.MarketExposureMapper;
import com.sportbet.risk.exposure.mapper.UserExposureMapper;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Tags;
import jakarta.annotation.PostConstruct;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicReference;

@Component
public class RiskExposureMetrics {

    private static final int TOP_N = 15;

    private final MeterRegistry meterRegistry;
    private final MarketExposureMapper marketExposureMapper;
    private final UserExposureMapper userExposureMapper;
    private final JdbcTemplate jdbcTemplate;

    private final AtomicReference<Double> marketCurrent = new AtomicReference<>(0.0);
    private final AtomicReference<Double> marketReserved = new AtomicReference<>(0.0);
    private final AtomicReference<Double> marketUtilization = new AtomicReference<>(0.0);
    private final AtomicReference<Double> userCurrent = new AtomicReference<>(0.0);
    private final Map<String, AtomicReference<Double>> topCurrentByKey = new ConcurrentHashMap<>();
    private final Map<String, AtomicReference<Double>> topReservedByKey = new ConcurrentHashMap<>();
    private final Set<String> registeredGaugeKeys = ConcurrentHashMap.newKeySet();

    public RiskExposureMetrics(MeterRegistry meterRegistry,
                               MarketExposureMapper marketExposureMapper,
                               UserExposureMapper userExposureMapper,
                               JdbcTemplate jdbcTemplate) {
        this.meterRegistry = meterRegistry;
        this.marketExposureMapper = marketExposureMapper;
        this.userExposureMapper = userExposureMapper;
        this.jdbcTemplate = jdbcTemplate;
    }

    @PostConstruct
    public void register() {
        Gauge.builder("market_exposure_current", marketCurrent, AtomicReference::get)
                .description("Sum of market current exposure").register(meterRegistry);
        Gauge.builder("exposure_reserved_total", marketReserved, AtomicReference::get)
                .description("Sum of market reserved exposure").register(meterRegistry);
        Gauge.builder("market_exposure_utilization", marketUtilization, AtomicReference::get)
                .description("Average market exposure utilization").register(meterRegistry);
        Gauge.builder("user_exposure_current", userCurrent, AtomicReference::get)
                .description("Sum of user current exposure").register(meterRegistry);
        Gauge.builder("risk_block_count", this, RiskExposureMetrics::blockCount)
                .description("Risk BLOCK decisions today").register(meterRegistry);
        Gauge.builder("risk_review_count", this, RiskExposureMetrics::reviewCount)
                .description("Risk REVIEW decisions today").register(meterRegistry);
        refresh();
    }

    public void refresh() {
        BigDecimal cur = BigDecimal.ZERO;
        BigDecimal res = BigDecimal.ZERO;
        BigDecimal max = BigDecimal.ZERO;
        List<MarketExposureEntity> all = marketExposureMapper.selectList(new LambdaQueryWrapper<>());
        for (MarketExposureEntity m : all) {
            cur = cur.add(safe(m.getCurrentExposure()));
            res = res.add(safe(m.getReservedExposure()));
            max = max.add(safe(m.getMaxExposure()));
        }
        marketCurrent.set(cur.doubleValue());
        marketReserved.set(res.doubleValue());
        marketUtilization.set(max.compareTo(BigDecimal.ZERO) > 0
                ? cur.add(res).divide(max, 4, RoundingMode.HALF_UP).doubleValue() : 0.0);

        BigDecimal userCur = BigDecimal.ZERO;
        for (UserExposureEntity u : userExposureMapper.selectList(new LambdaQueryWrapper<>())) {
            userCur = userCur.add(safe(u.getCurrentExposure()));
        }
        userCurrent.set(userCur.doubleValue());
        refreshTopMarketGauges(all);
    }

    private void refreshTopMarketGauges(List<MarketExposureEntity> all) {
        List<MarketExposureEntity> top = all.stream()
                .sorted(Comparator.comparing((MarketExposureEntity m) ->
                        safe(m.getCurrentExposure()).add(safe(m.getReservedExposure()))).reversed())
                .limit(TOP_N)
                .toList();

        Set<String> activeKeys = new HashSet<>();
        for (MarketExposureEntity m : top) {
            String gaugeKey = m.getMatchId() + ":" + m.getOddsId();
            activeKeys.add(gaugeKey);
            AtomicReference<Double> curRef = topCurrentByKey.computeIfAbsent(gaugeKey, k -> new AtomicReference<>(0.0));
            AtomicReference<Double> resRef = topReservedByKey.computeIfAbsent(gaugeKey, k -> new AtomicReference<>(0.0));
            curRef.set(safe(m.getCurrentExposure()).doubleValue());
            resRef.set(safe(m.getReservedExposure()).doubleValue());
            ensureTopGaugeRegistered(gaugeKey, m.getMatchId(), m.getOddsId(), curRef, resRef);
        }
        topCurrentByKey.keySet().retainAll(activeKeys);
        topReservedByKey.keySet().retainAll(activeKeys);
    }

    private void ensureTopGaugeRegistered(String gaugeKey, Long matchId, Long oddsId,
                                          AtomicReference<Double> curRef, AtomicReference<Double> resRef) {
        if (!registeredGaugeKeys.add(gaugeKey)) {
            return;
        }
        Tags tags = Tags.of("match_id", String.valueOf(matchId), "market_id", String.valueOf(oddsId));
        Gauge.builder("market_exposure_by_match", curRef, AtomicReference::get)
                .tags(tags)
                .description("Top-N market current exposure (aggregated, capped)")
                .register(meterRegistry);
        Gauge.builder("market_exposure_reserved_by_match", resRef, AtomicReference::get)
                .tags(tags)
                .description("Top-N market reserved exposure (aggregated, capped)")
                .register(meterRegistry);
    }

    private static BigDecimal safe(BigDecimal v) {
        return v != null ? v : BigDecimal.ZERO;
    }

    private double blockCount() {
        Long cnt = jdbcTemplate.queryForObject(
                "SELECT COUNT(1) FROM risk_decision_log WHERE decision = 'BLOCK' AND create_time >= CURDATE()",
                Long.class);
        return cnt != null ? cnt.doubleValue() : 0;
    }

    private double reviewCount() {
        Long cnt = jdbcTemplate.queryForObject(
                "SELECT COUNT(1) FROM risk_case WHERE status = 'PENDING' AND created_at >= CURDATE()",
                Long.class);
        return cnt != null ? cnt.doubleValue() : 0;
    }
}
