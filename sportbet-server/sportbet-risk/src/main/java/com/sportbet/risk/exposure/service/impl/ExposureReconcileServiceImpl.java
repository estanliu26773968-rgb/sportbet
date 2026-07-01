package com.sportbet.risk.exposure.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sportbet.common.util.SnowflakeIdGenerator;
import com.sportbet.risk.exposure.domain.entity.MarketExposureEntity;
import com.sportbet.risk.exposure.domain.entity.RiskReconcileDeadLetterEntity;
import com.sportbet.risk.exposure.domain.entity.RiskReconcileLogEntity;
import com.sportbet.risk.exposure.mapper.MarketExposureMapper;
import com.sportbet.risk.exposure.mapper.RiskReconcileDeadLetterMapper;
import com.sportbet.risk.exposure.mapper.RiskReconcileLogMapper;
import com.sportbet.risk.exposure.service.ExposureReconcileService;
import com.sportbet.risk.exposure.support.ExposureRedisExecutor;
import com.sportbet.risk.exposure.support.ExposureRedisScript;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
public class ExposureReconcileServiceImpl implements ExposureReconcileService {

    public static final int TOTAL_SHARDS = 8;
    private static final int MAX_RETRIES = 3;

    private final MarketExposureMapper marketExposureMapper;
    private final ExposureRedisExecutor redisExecutor;
    private final RiskReconcileLogMapper reconcileLogMapper;
    private final RiskReconcileDeadLetterMapper deadLetterMapper;
    private final SnowflakeIdGenerator snowflakeIdGenerator;
    private final ObjectMapper objectMapper;

    public ExposureReconcileServiceImpl(MarketExposureMapper marketExposureMapper,
                                        ExposureRedisExecutor redisExecutor,
                                        RiskReconcileLogMapper reconcileLogMapper,
                                        RiskReconcileDeadLetterMapper deadLetterMapper,
                                        SnowflakeIdGenerator snowflakeIdGenerator,
                                        ObjectMapper objectMapper) {
        this.marketExposureMapper = marketExposureMapper;
        this.redisExecutor = redisExecutor;
        this.reconcileLogMapper = reconcileLogMapper;
        this.deadLetterMapper = deadLetterMapper;
        this.snowflakeIdGenerator = snowflakeIdGenerator;
        this.objectMapper = objectMapper;
    }

    @Override
    public int reconcileAllMarkets(boolean autoFix) {
        int fixed = 0;
        for (int shard = 0; shard < TOTAL_SHARDS; shard++) {
            fixed += reconcileShard(shard, TOTAL_SHARDS, autoFix);
        }
        return fixed;
    }

    @Override
    public int reconcileShard(int shardId, int totalShards, boolean autoFix) {
        List<MarketExposureEntity> markets = marketExposureMapper.selectList(new LambdaQueryWrapper<>());
        int fixed = 0;
        for (MarketExposureEntity market : markets) {
            if (market.getOddsId() == null || Math.floorMod(market.getOddsId(), totalShards) != shardId) {
                continue;
            }
            try {
                if (reconcileMarketWithRetry(market, autoFix, shardId)) {
                    fixed++;
                }
            } catch (Exception ex) {
                writeDeadLetter(shardId, market, ex, MAX_RETRIES);
                log.error("[EXPOSURE] reconcile shard={} oddsId={} failed", shardId, market.getOddsId(), ex);
            }
        }
        return fixed;
    }

    private boolean reconcileMarketWithRetry(MarketExposureEntity market, boolean autoFix, int shardId) {
        Exception last = null;
        for (int attempt = 1; attempt <= MAX_RETRIES; attempt++) {
            try {
                return reconcileSingleMarket(market, autoFix);
            } catch (Exception ex) {
                last = ex;
                log.warn("[EXPOSURE] reconcile retry shard={} oddsId={} attempt={}/{}",
                        shardId, market.getOddsId(), attempt, MAX_RETRIES);
            }
        }
        if (last != null) {
            throw new RuntimeException(last);
        }
        return false;
    }

    private boolean reconcileSingleMarket(MarketExposureEntity market, boolean autoFix) {
        String redisKey = ExposureRedisScript.marketKey(market.getTenantId(), market.getOddsId());
        ExposureRedisExecutor.ExposureHashSnapshot snap = redisExecutor.readHash(redisKey);
        BigDecimal redisCurrent = snap != null ? snap.current() : BigDecimal.ZERO;
        BigDecimal redisReserved = snap != null ? snap.reserved() : BigDecimal.ZERO;
        boolean mismatch = snap == null
                || market.getCurrentExposure().compareTo(redisCurrent) != 0
                || market.getReservedExposure().compareTo(redisReserved) != 0;
        if (!mismatch) {
            return false;
        }
        BigDecimal diff = market.getCurrentExposure().subtract(redisCurrent).abs()
                .add(market.getReservedExposure().subtract(redisReserved).abs());
        String fixAction = null;
        if (autoFix) {
            redisExecutor.syncFromDb(redisKey, market.getMaxExposure(),
                    market.getCurrentExposure(), market.getReservedExposure(), market.getVersion());
            fixAction = "SYNC_REDIS_FROM_MYSQL";
        }
        RiskReconcileLogEntity logRow = new RiskReconcileLogEntity();
        logRow.setId(snowflakeIdGenerator.nextId());
        logRow.setTenantId(market.getTenantId());
        logRow.setReconcileType("MARKET_EXPOSURE");
        logRow.setTargetKey(redisKey);
        logRow.setMysqlCurrent(market.getCurrentExposure());
        logRow.setMysqlReserved(market.getReservedExposure());
        logRow.setRedisCurrent(redisCurrent);
        logRow.setRedisReserved(redisReserved);
        logRow.setDiffAmount(diff);
        logRow.setAutoFixed(autoFix ? 1 : 0);
        logRow.setFixAction(fixAction);
        logRow.setCreatedAt(LocalDateTime.now());
        reconcileLogMapper.insert(logRow);
        log.warn("[EXPOSURE] reconcile mismatch key={} mysql=({},{}) redis=({},{}) fixed={}",
                redisKey, market.getCurrentExposure(), market.getReservedExposure(),
                redisCurrent, redisReserved, autoFix);
        return autoFix;
    }

    private void writeDeadLetter(int shardId, MarketExposureEntity market, Exception ex, int retries) {
        try {
            Map<String, Object> payload = new HashMap<>();
            payload.put("oddsId", market.getOddsId());
            payload.put("matchId", market.getMatchId());
            payload.put("tenantId", market.getTenantId());
            RiskReconcileDeadLetterEntity row = new RiskReconcileDeadLetterEntity();
            row.setId(snowflakeIdGenerator.nextId());
            row.setTenantId(market.getTenantId());
            row.setShardId(shardId);
            row.setTargetKey(ExposureRedisScript.marketKey(market.getTenantId(), market.getOddsId()));
            row.setReconcileType("MARKET_EXPOSURE");
            row.setErrorMessage(ex.getMessage() != null ? ex.getMessage().substring(0, Math.min(2000, ex.getMessage().length())) : ex.getClass().getSimpleName());
            row.setPayloadJson(objectMapper.writeValueAsString(payload));
            row.setRetryCount(retries);
            row.setCreatedAt(LocalDateTime.now());
            deadLetterMapper.insert(row);
        } catch (Exception ignored) {
            log.error("[EXPOSURE] failed to write dead letter for oddsId={}", market.getOddsId());
        }
    }
}
