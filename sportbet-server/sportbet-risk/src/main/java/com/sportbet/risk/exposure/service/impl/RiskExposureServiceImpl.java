package com.sportbet.risk.exposure.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sportbet.common.enums.ResultCodeEnum;
import com.sportbet.common.exception.BizException;
import com.sportbet.common.tenant.TenantContext;
import com.sportbet.common.util.SnowflakeIdGenerator;
import com.sportbet.risk.exposure.domain.dto.ExposureCheckRequest;
import com.sportbet.risk.exposure.domain.dto.ExposureLegDTO;
import com.sportbet.risk.exposure.domain.entity.ExposureReservationEntity;
import com.sportbet.risk.exposure.domain.entity.MarketExposureEntity;
import com.sportbet.risk.exposure.domain.entity.ParlayExposureEntity;
import com.sportbet.risk.exposure.domain.entity.UserExposureEntity;
import com.sportbet.risk.exposure.domain.enums.ExposureStateEnum;
import com.sportbet.risk.exposure.domain.vo.ExposureCheckResult;
import com.sportbet.risk.exposure.domain.vo.ExposureReserveResult;
import com.sportbet.risk.exposure.mapper.ExposureLimitConfigMapper;
import com.sportbet.risk.exposure.mapper.ExposureReservationMapper;
import com.sportbet.risk.exposure.mapper.MarketExposureMapper;
import com.sportbet.risk.exposure.mapper.ParlayExposureMapper;
import com.sportbet.risk.exposure.mapper.UserExposureMapper;
import com.sportbet.risk.exposure.service.RiskExposureService;
import com.sportbet.risk.exposure.support.ExposureLiabilityUtil;
import com.sportbet.risk.exposure.support.ExposureRedisExecutor;
import com.sportbet.risk.exposure.support.ExposureRedisScript;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import jakarta.annotation.PostConstruct;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
public class RiskExposureServiceImpl implements RiskExposureService {

    private static final BigDecimal DEFAULT_MARKET_MAX = new BigDecimal("500000.0000");
    private static final BigDecimal DEFAULT_USER_MAX = new BigDecimal("200000.0000");
    private static final int RESERVE_TTL_MINUTES = 5;
    private static final String RESERVATION_PREFIX = "EXP";

    private final MarketExposureMapper marketExposureMapper;
    private final UserExposureMapper userExposureMapper;
    private final ParlayExposureMapper parlayExposureMapper;
    private final ExposureReservationMapper reservationMapper;
    private final ExposureLimitConfigMapper limitConfigMapper;
    private final ExposureRedisExecutor redisExecutor;
    private final SnowflakeIdGenerator snowflakeIdGenerator;
    private final ObjectMapper objectMapper;

    public RiskExposureServiceImpl(MarketExposureMapper marketExposureMapper,
                                   UserExposureMapper userExposureMapper,
                                   ParlayExposureMapper parlayExposureMapper,
                                   ExposureReservationMapper reservationMapper,
                                   ExposureLimitConfigMapper limitConfigMapper,
                                   ExposureRedisExecutor redisExecutor,
                                   SnowflakeIdGenerator snowflakeIdGenerator,
                                   ObjectMapper objectMapper) {
        this.marketExposureMapper = marketExposureMapper;
        this.userExposureMapper = userExposureMapper;
        this.parlayExposureMapper = parlayExposureMapper;
        this.reservationMapper = reservationMapper;
        this.limitConfigMapper = limitConfigMapper;
        this.redisExecutor = redisExecutor;
        this.snowflakeIdGenerator = snowflakeIdGenerator;
        this.objectMapper = objectMapper;
    }

    @PostConstruct
    public void onStartup() {
        log.info("[EXPOSURE] RiskExposureServiceImpl loaded");
    }

    @Override
    public ExposureCheckResult checkExposure(ExposureCheckRequest request) {
        log.info("[EXPOSURE] enter checkExposure userId={} bizOrderNo={} liability={}",
                request.getUserId(), request.getBizOrderNo(), request.getTotalLiability());
        validateRequest(request);
        long tenantId = resolveTenantId(request);
        String currency = resolveCurrency(request);
        BigDecimal totalLiability = request.getTotalLiability();

        UserExposureEntity userExp = loadUserExposure(tenantId, request.getUserId(), currency);
        BigDecimal userAvailable = available(userExp,
                ExposureRedisScript.userKey(tenantId, request.getUserId(), currency));

        List<ExposureCheckResult.LegAvailability> legAvails = new ArrayList<>();
        boolean allowed = totalLiability.compareTo(userAvailable) <= 0;
        String message = allowed ? null : "用户敞口超限";

        List<ExposureLegDTO> legs = normalizeLegs(request);
        for (ExposureLegDTO leg : legs) {
            MarketExposureEntity market = loadMarketExposure(tenantId, leg);
            String marketKey = ExposureRedisScript.marketKey(tenantId, leg.getOddsId());
            BigDecimal avail = available(market, marketKey);
            legAvails.add(ExposureCheckResult.LegAvailability.builder()
                    .oddsId(leg.getOddsId())
                    .available(avail)
                    .requested(leg.getAllocatedLiability())
                    .build());
            if (allowed && leg.getAllocatedLiability().compareTo(avail) > 0) {
                allowed = false;
                message = "盘口敞口超限 oddsId=" + leg.getOddsId();
            }
        }

        if (allowed) {
            log.info("[EXPOSURE] checkExposure allowed userId={} bizOrderNo={}",
                    request.getUserId(), request.getBizOrderNo());
        } else {
            log.info("[EXPOSURE] checkExposure reject userId={} bizOrderNo={} reason={}",
                    request.getUserId(), request.getBizOrderNo(), message);
        }
        return ExposureCheckResult.builder()
                .allowed(allowed)
                .rejectCode(allowed ? null : ResultCodeEnum.BET_LIMIT_EXCEEDED.name())
                .message(message)
                .userAvailable(userAvailable)
                .legAvailabilities(legAvails)
                .build();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ExposureReserveResult reserveExposure(ExposureCheckRequest request) {
        log.info("[EXPOSURE] enter reserveExposure userId={} bizOrderNo={} idempotentKey={} liability={}",
                request.getUserId(), request.getBizOrderNo(), request.getIdempotentKey(),
                request.getTotalLiability());
        validateRequest(request);
        long tenantId = resolveTenantId(request);
        String currency = resolveCurrency(request);

        ExposureReservationEntity existing = reservationMapper.selectByUserAndIdempotent(
                request.getUserId(), request.getIdempotentKey());
        if (existing != null) {
            log.info("[EXPOSURE] reserve duplicate (db) reservationNo={} bizOrderNo={}",
                    existing.getReservationNo(), existing.getBizOrderNo());
            return toReserveResult(existing, true);
        }

        String cachedNo = redisExecutor.getCachedReservationNo(request.getUserId(), request.getIdempotentKey());
        if (StringUtils.hasText(cachedNo)) {
            ExposureReservationEntity cached = reservationMapper.selectByReservationNo(cachedNo);
            if (cached != null) {
                return toReserveResult(cached, true);
            }
        }

        ExposureCheckResult check = checkExposure(request);
        if (!check.isAllowed()) {
            log.info("[EXPOSURE] reserve reject userId={} bizOrderNo={} reason={}",
                    request.getUserId(), request.getBizOrderNo(), check.getMessage());
            throw new BizException(ResultCodeEnum.BET_LIMIT_EXCEEDED,
                    check.getMessage() != null ? check.getMessage() : "超过投注限额");
        }

        String reservationNo = RESERVATION_PREFIX + snowflakeIdGenerator.nextId();
        List<ExposureLegDTO> legs = normalizeLegs(request);
        List<ExposureRedisExecutor.ReserveOp> redisOps = buildRedisOps(tenantId, request.getUserId(), currency, legs,
                request.getTotalLiability());

        if (!redisExecutor.batchReserve(redisOps)) {
            log.info("[EXPOSURE] reserve reject (redis lua) userId={} bizOrderNo={}",
                    request.getUserId(), request.getBizOrderNo());
            throw new BizException(ResultCodeEnum.BET_LIMIT_EXCEEDED, "敞口预占失败");
        }

        try {
            persistReservation(request, tenantId, currency, reservationNo, legs, redisOps);
            redisExecutor.cacheIdempotent(request.getUserId(), request.getIdempotentKey(), reservationNo);
            redisExecutor.cacheParlayExposure(request.getBizOrderNo(), request.getTotalLiability(),
                    request.getUserId(), reservationNo);

            ExposureReservationEntity created = reservationMapper.selectByReservationNo(reservationNo);
            log.info("[EXPOSURE] reserve success reservationNo={} bizOrderNo={} liability={}",
                    reservationNo, request.getBizOrderNo(), request.getTotalLiability());
            return toReserveResult(created, false);
        } catch (DuplicateKeyException dup) {
            redisExecutor.batchReleaseReserved(redisOps);
            ExposureReservationEntity dupRow = reservationMapper.selectByUserAndIdempotent(
                    request.getUserId(), request.getIdempotentKey());
            if (dupRow != null) {
                return toReserveResult(dupRow, true);
            }
            throw new BizException(ResultCodeEnum.BET_LIMIT_EXCEEDED, "敞口预占冲突");
        } catch (Exception ex) {
            redisExecutor.batchReleaseReserved(redisOps);
            if (ex instanceof RuntimeException runtimeEx) {
                throw runtimeEx;
            }
            throw new BizException(ResultCodeEnum.SYSTEM_BUSY, ex.getMessage());
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void commitExposure(String bizOrderNo) {
        log.info("[EXPOSURE] commit bizOrderNo={}", bizOrderNo);
        if (!StringUtils.hasText(bizOrderNo)) {
            return;
        }
        ExposureReservationEntity reservation = reservationMapper.selectByBizOrderNo(bizOrderNo);
        if (reservation == null) {
            return;
        }
        if (ExposureStateEnum.COMMITTED.name().equals(reservation.getState())) {
            return;
        }
        if (ExposureStateEnum.RELEASED.name().equals(reservation.getState())) {
            return;
        }
        if (!ExposureStateEnum.RESERVED.name().equals(reservation.getState())) {
            return;
        }

        List<LegDetail> legDetails = parseLegDetails(reservation.getLegDetailsJson());
        applyDbCommit(reservation, legDetails);
        applyRedisCommit(reservation, legDetails);

        int updated = reservationMapper.transitionState(reservation.getId(),
                ExposureStateEnum.RESERVED.name(),
                ExposureStateEnum.COMMITTED.name(),
                null,
                reservation.getVersion());
        if (updated == 0) {
            throw new BizException(ResultCodeEnum.SYSTEM_BUSY, "敞口提交状态冲突");
        }

        ParlayExposureEntity parlayExp = parlayExposureMapper.selectByOrderNo(bizOrderNo);
        if (parlayExp != null && ExposureStateEnum.RESERVED.name().equals(parlayExp.getState())) {
            parlayExposureMapper.transitionState(parlayExp.getId(),
                    ExposureStateEnum.RESERVED.name(),
                    ExposureStateEnum.COMMITTED.name(),
                    parlayExp.getVersion());
        }
        redisExecutor.updateParlayState(bizOrderNo, ExposureStateEnum.COMMITTED.name());
        log.info("[EXPOSURE] commit success bizOrderNo={}", bizOrderNo);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void releaseExposure(String reservationNo, String reason) {
        log.info("[EXPOSURE] release reservationNo={} reason={}", reservationNo, reason);
        if (!StringUtils.hasText(reservationNo)) {
            return;
        }
        ExposureReservationEntity reservation = reservationMapper.selectByReservationNo(reservationNo);
        if (reservation == null) {
            return;
        }
        releaseReservationInternal(reservation, reason);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void releaseExposureByOrderNo(String bizOrderNo, String reason) {
        log.info("[EXPOSURE] release bizOrderNo={} reason={}", bizOrderNo, reason);
        if (!StringUtils.hasText(bizOrderNo)) {
            return;
        }
        ExposureReservationEntity reservation = reservationMapper.selectByBizOrderNo(bizOrderNo);
        if (reservation == null) {
            return;
        }
        releaseReservationInternal(reservation, reason);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void releaseExposureOnSettle(String bizOrderNo, String settleResult) {
        settleExposure(bizOrderNo, "SETTLE:" + settleResult);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void releaseOnSettle(String bizOrderNo, String settleResult) {
        releaseExposureOnSettle(bizOrderNo, settleResult);
    }

    private void settleExposure(String bizOrderNo, String reason) {
        log.info("[EXPOSURE] settle bizOrderNo={} reason={}", bizOrderNo, reason);
        if (!StringUtils.hasText(bizOrderNo)) {
            return;
        }
        ExposureReservationEntity reservation = reservationMapper.selectByBizOrderNo(bizOrderNo);
        if (reservation == null) {
            return;
        }
        if (ExposureStateEnum.SETTLED.name().equals(reservation.getState())) {
            return;
        }
        if (!ExposureStateEnum.COMMITTED.name().equals(reservation.getState())) {
            log.warn("[EXPOSURE] settle skipped, reservationNo={} state={}",
                    reservation.getReservationNo(), reservation.getState());
            return;
        }

        List<LegDetail> legDetails = parseLegDetails(reservation.getLegDetailsJson());
        applyDbReleaseCurrent(reservation, legDetails);
        applyRedisReleaseCurrent(reservation, legDetails);

        int claimed = reservationMapper.transitionState(
                reservation.getId(),
                ExposureStateEnum.COMMITTED.name(),
                ExposureStateEnum.SETTLED.name(),
                reason,
                reservation.getVersion());
        if (claimed == 0) {
            log.debug("[EXPOSURE] settle concurrent skip reservationNo={}", reservation.getReservationNo());
            return;
        }

        ParlayExposureEntity parlayExp = parlayExposureMapper.selectByOrderNo(bizOrderNo);
        if (parlayExp != null && ExposureStateEnum.COMMITTED.name().equals(parlayExp.getState())) {
            parlayExposureMapper.transitionState(parlayExp.getId(),
                    ExposureStateEnum.COMMITTED.name(),
                    ExposureStateEnum.SETTLED.name(),
                    parlayExp.getVersion());
        }
        redisExecutor.updateParlayState(bizOrderNo, ExposureStateEnum.SETTLED.name());
        log.info("[EXPOSURE] settle success reservationNo={} bizOrderNo={} reason={}",
                reservation.getReservationNo(), bizOrderNo, reason);
    }

    private void releaseReservationInternal(ExposureReservationEntity reservation, String reason) {
        if (ExposureStateEnum.RELEASED.name().equals(reservation.getState())
                || ExposureStateEnum.SETTLED.name().equals(reservation.getState())) {
            return;
        }

        String previousState = reservation.getState();
        int claimed = reservationMapper.transitionState(
                reservation.getId(),
                previousState,
                ExposureStateEnum.RELEASED.name(),
                reason,
                reservation.getVersion());
        if (claimed == 0) {
            log.debug("release skipped (concurrent or already released), reservationNo={}",
                    reservation.getReservationNo());
            return;
        }

        List<LegDetail> legDetails = parseLegDetails(reservation.getLegDetailsJson());
        if (ExposureStateEnum.RESERVED.name().equals(previousState)) {
            applyDbReleaseReserved(reservation, legDetails);
            applyRedisReleaseReserved(reservation, legDetails);
        } else if (ExposureStateEnum.COMMITTED.name().equals(previousState)) {
            applyDbReleaseCurrent(reservation, legDetails);
            applyRedisReleaseCurrent(reservation, legDetails);
        }

        ParlayExposureEntity parlayExp = parlayExposureMapper.selectByOrderNo(reservation.getBizOrderNo());
        if (parlayExp != null && !ExposureStateEnum.RELEASED.name().equals(parlayExp.getState())) {
            parlayExposureMapper.transitionState(parlayExp.getId(),
                    parlayExp.getState(),
                    ExposureStateEnum.RELEASED.name(),
                    parlayExp.getVersion());
        }
        redisExecutor.updateParlayState(reservation.getBizOrderNo(), ExposureStateEnum.RELEASED.name());
        log.info("[EXPOSURE] release success reservationNo={} bizOrderNo={} previousState={}",
                reservation.getReservationNo(), reservation.getBizOrderNo(), previousState);
    }

    private void persistReservation(ExposureCheckRequest request, long tenantId, String currency,
                                    String reservationNo, List<ExposureLegDTO> legs,
                                    List<ExposureRedisExecutor.ReserveOp> redisOps) throws Exception {
        LocalDateTime now = LocalDateTime.now();
        List<Map<String, Object>> legJson = new ArrayList<>();
        for (ExposureLegDTO leg : legs) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("oddsId", leg.getOddsId());
            row.put("matchId", leg.getMatchId());
            row.put("allocatedLiability", leg.getAllocatedLiability());
            legJson.add(row);

            MarketExposureEntity market = loadOrCreateMarketExposure(tenantId, leg);
            int rows = marketExposureMapper.addReserved(market.getId(), leg.getAllocatedLiability(), market.getVersion());
            if (rows == 0) {
                throw new BizException(ResultCodeEnum.BET_LIMIT_EXCEEDED, "盘口敞口DB预占失败");
            }
        }

        UserExposureEntity user = loadOrCreateUserExposure(tenantId, request.getUserId(), currency);
        int userRows = userExposureMapper.addReserved(user.getId(), request.getTotalLiability(), user.getVersion());
        if (userRows == 0) {
            throw new BizException(ResultCodeEnum.BET_LIMIT_EXCEEDED, "用户敞口DB预占失败");
        }

        ExposureReservationEntity reservation = new ExposureReservationEntity();
        reservation.setId(snowflakeIdGenerator.nextId());
        reservation.setReservationNo(reservationNo);
        reservation.setTenantId(tenantId);
        reservation.setUserId(request.getUserId());
        reservation.setBizType(request.getBizType());
        reservation.setBizOrderNo(request.getBizOrderNo());
        reservation.setIdempotentKey(request.getIdempotentKey());
        reservation.setTotalLiability(request.getTotalLiability());
        reservation.setCurrency(currency);
        reservation.setState(ExposureStateEnum.RESERVED.name());
        reservation.setLegDetailsJson(objectMapper.writeValueAsString(legJson));
        reservation.setExpireAt(now.plusMinutes(RESERVE_TTL_MINUTES));
        reservation.setVersion(0);
        reservation.setCreatedAt(now);
        reservation.setUpdatedAt(now);
        reservationMapper.insert(reservation);

        ParlayExposureEntity parlayExposure = new ParlayExposureEntity();
        parlayExposure.setId(snowflakeIdGenerator.nextId());
        parlayExposure.setTenantId(tenantId);
        parlayExposure.setOrderNo(request.getBizOrderNo());
        parlayExposure.setUserId(request.getUserId());
        parlayExposure.setReservationNo(reservationNo);
        parlayExposure.setTotalLiability(request.getTotalLiability());
        parlayExposure.setLegCount(legs.size());
        parlayExposure.setLegAllocationsJson(objectMapper.writeValueAsString(legJson));
        parlayExposure.setState(ExposureStateEnum.RESERVED.name());
        parlayExposure.setIdempotentKey(request.getIdempotentKey());
        parlayExposure.setVersion(0);
        parlayExposure.setCreatedAt(now);
        parlayExposure.setUpdatedAt(now);
        parlayExposureMapper.insert(parlayExposure);
    }

    private void applyDbCommit(ExposureReservationEntity reservation, List<LegDetail> legDetails) {
        long tenantId = reservation.getTenantId();
        for (LegDetail leg : legDetails) {
            MarketExposureEntity market = loadMarketExposure(tenantId, leg.oddsId());
            if (market == null) {
                continue;
            }
            int rows = marketExposureMapper.commitReserved(market.getId(), leg.liability(), market.getVersion());
            if (rows == 0) {
                throw new BizException(ResultCodeEnum.SYSTEM_BUSY, "盘口敞口提交失败");
            }
        }
        UserExposureEntity user = loadUserExposure(tenantId, reservation.getUserId(), reservation.getCurrency());
        if (user != null) {
            int rows = userExposureMapper.commitReserved(user.getId(), reservation.getTotalLiability(), user.getVersion());
            if (rows == 0) {
                throw new BizException(ResultCodeEnum.SYSTEM_BUSY, "用户敞口提交失败");
            }
        }
    }

    private void applyRedisCommit(ExposureReservationEntity reservation, List<LegDetail> legDetails) {
        long tenantId = reservation.getTenantId();
        List<ExposureRedisExecutor.ReserveOp> ops = new ArrayList<>();
        for (LegDetail leg : legDetails) {
            MarketExposureEntity market = loadMarketExposure(tenantId, leg.oddsId());
            if (market == null) {
                continue;
            }
            ops.add(new ExposureRedisExecutor.ReserveOp(
                    ExposureRedisScript.marketKey(tenantId, leg.oddsId()),
                    leg.liability(),
                    market.getMaxExposure()));
        }
        UserExposureEntity user = loadUserExposure(tenantId, reservation.getUserId(), reservation.getCurrency());
        if (user != null) {
            ops.add(new ExposureRedisExecutor.ReserveOp(
                    ExposureRedisScript.userKey(tenantId, reservation.getUserId(), reservation.getCurrency()),
                    reservation.getTotalLiability(),
                    user.getMaxExposure()));
        }
        redisExecutor.batchCommit(ops);
    }

    private void applyDbReleaseReserved(ExposureReservationEntity reservation, List<LegDetail> legDetails) {
        long tenantId = reservation.getTenantId();
        for (LegDetail leg : legDetails) {
            MarketExposureEntity market = loadMarketExposure(tenantId, leg.oddsId());
            if (market != null) {
                marketExposureMapper.releaseReserved(market.getId(), leg.liability(), market.getVersion());
            }
        }
        UserExposureEntity user = loadUserExposure(tenantId, reservation.getUserId(), reservation.getCurrency());
        if (user != null) {
            userExposureMapper.releaseReserved(user.getId(), reservation.getTotalLiability(), user.getVersion());
        }
    }

    private void applyRedisReleaseReserved(ExposureReservationEntity reservation, List<LegDetail> legDetails) {
        long tenantId = reservation.getTenantId();
        List<ExposureRedisExecutor.ReserveOp> ops = buildReleaseOps(reservation, legDetails, tenantId);
        redisExecutor.batchReleaseReserved(ops);
    }

    private void applyDbReleaseCurrent(ExposureReservationEntity reservation, List<LegDetail> legDetails) {
        long tenantId = reservation.getTenantId();
        for (LegDetail leg : legDetails) {
            MarketExposureEntity market = loadMarketExposure(tenantId, leg.oddsId());
            if (market != null) {
                marketExposureMapper.releaseCurrent(market.getId(), leg.liability(), market.getVersion());
            }
        }
        UserExposureEntity user = loadUserExposure(tenantId, reservation.getUserId(), reservation.getCurrency());
        if (user != null) {
            userExposureMapper.releaseCurrent(user.getId(), reservation.getTotalLiability(), user.getVersion());
        }
    }

    private void applyRedisReleaseCurrent(ExposureReservationEntity reservation, List<LegDetail> legDetails) {
        long tenantId = reservation.getTenantId();
        List<ExposureRedisExecutor.ReserveOp> ops = buildReleaseOps(reservation, legDetails, tenantId);
        redisExecutor.batchReleaseCurrent(ops);
    }

    private List<ExposureRedisExecutor.ReserveOp> buildReleaseOps(ExposureReservationEntity reservation,
                                                                  List<LegDetail> legDetails,
                                                                  long tenantId) {
        List<ExposureRedisExecutor.ReserveOp> ops = new ArrayList<>();
        for (LegDetail leg : legDetails) {
            MarketExposureEntity market = loadMarketExposure(tenantId, leg.oddsId());
            if (market != null) {
                ops.add(new ExposureRedisExecutor.ReserveOp(
                        ExposureRedisScript.marketKey(tenantId, leg.oddsId()),
                        leg.liability(),
                        market.getMaxExposure()));
            }
        }
        UserExposureEntity user = loadUserExposure(tenantId, reservation.getUserId(), reservation.getCurrency());
        if (user != null) {
            ops.add(new ExposureRedisExecutor.ReserveOp(
                    ExposureRedisScript.userKey(tenantId, reservation.getUserId(), reservation.getCurrency()),
                    reservation.getTotalLiability(),
                    user.getMaxExposure()));
        }
        return ops;
    }

    private List<ExposureRedisExecutor.ReserveOp> buildRedisOps(long tenantId, Long userId, String currency,
                                                                  List<ExposureLegDTO> legs,
                                                                  BigDecimal totalLiability) {
        List<ExposureRedisExecutor.ReserveOp> ops = new ArrayList<>();
        for (ExposureLegDTO leg : legs) {
            MarketExposureEntity market = loadOrCreateMarketExposure(tenantId, leg);
            ops.add(new ExposureRedisExecutor.ReserveOp(
                    ExposureRedisScript.marketKey(tenantId, leg.getOddsId()),
                    leg.getAllocatedLiability(),
                    market.getMaxExposure()));
        }
        UserExposureEntity user = loadOrCreateUserExposure(tenantId, userId, currency);
        ops.add(new ExposureRedisExecutor.ReserveOp(
                ExposureRedisScript.userKey(tenantId, userId, currency),
                totalLiability,
                user.getMaxExposure()));
        return ops;
    }

    private MarketExposureEntity loadMarketExposure(long tenantId, ExposureLegDTO leg) {
        return marketExposureMapper.selectOne(new LambdaQueryWrapper<MarketExposureEntity>()
                .eq(MarketExposureEntity::getTenantId, tenantId)
                .eq(MarketExposureEntity::getOddsId, leg.getOddsId()));
    }

    private MarketExposureEntity loadMarketExposure(long tenantId, Long oddsId) {
        return marketExposureMapper.selectOne(new LambdaQueryWrapper<MarketExposureEntity>()
                .eq(MarketExposureEntity::getTenantId, tenantId)
                .eq(MarketExposureEntity::getOddsId, oddsId));
    }

    private MarketExposureEntity loadOrCreateMarketExposure(long tenantId, ExposureLegDTO leg) {
        MarketExposureEntity existing = loadMarketExposure(tenantId, leg);
        if (existing != null) {
            return existing;
        }
        BigDecimal max = resolveMarketMax(tenantId, leg.getOddsId());
        LocalDateTime now = LocalDateTime.now();
        MarketExposureEntity entity = new MarketExposureEntity();
        entity.setId(snowflakeIdGenerator.nextId());
        entity.setTenantId(tenantId);
        entity.setMatchId(leg.getMatchId());
        entity.setOddsId(leg.getOddsId());
        entity.setMarketType(leg.getMarketType() != null ? leg.getMarketType() : "");
        entity.setSelection(leg.getSelection() != null ? leg.getSelection() : "");
        entity.setMaxExposure(max);
        entity.setCurrentExposure(BigDecimal.ZERO);
        entity.setReservedExposure(BigDecimal.ZERO);
        entity.setSettledExposure(BigDecimal.ZERO);
        entity.setVersion(0);
        entity.setCreatedAt(now);
        entity.setUpdatedAt(now);
        try {
            marketExposureMapper.insert(entity);
        } catch (DuplicateKeyException ignored) {
            return loadMarketExposure(tenantId, leg);
        }
        return entity;
    }

    private UserExposureEntity loadUserExposure(long tenantId, Long userId, String currency) {
        return userExposureMapper.selectOne(new LambdaQueryWrapper<UserExposureEntity>()
                .eq(UserExposureEntity::getTenantId, tenantId)
                .eq(UserExposureEntity::getUserId, userId)
                .eq(UserExposureEntity::getCurrency, currency));
    }

    private UserExposureEntity loadOrCreateUserExposure(long tenantId, Long userId, String currency) {
        UserExposureEntity existing = loadUserExposure(tenantId, userId, currency);
        if (existing != null) {
            return existing;
        }
        BigDecimal max = resolveUserMax(tenantId);
        LocalDateTime now = LocalDateTime.now();
        UserExposureEntity entity = new UserExposureEntity();
        entity.setId(snowflakeIdGenerator.nextId());
        entity.setTenantId(tenantId);
        entity.setUserId(userId);
        entity.setCurrency(currency);
        entity.setMaxExposure(max);
        entity.setCurrentExposure(BigDecimal.ZERO);
        entity.setReservedExposure(BigDecimal.ZERO);
        entity.setSettledExposure(BigDecimal.ZERO);
        entity.setVersion(0);
        entity.setCreatedAt(now);
        entity.setUpdatedAt(now);
        try {
            userExposureMapper.insert(entity);
        } catch (DuplicateKeyException ignored) {
            return loadUserExposure(tenantId, userId, currency);
        }
        return entity;
    }

    private void syncMarketRedis(long tenantId, Long oddsId) {
        MarketExposureEntity market = loadMarketExposure(tenantId, oddsId);
        if (market != null) {
            redisExecutor.syncFromDb(
                    ExposureRedisScript.marketKey(tenantId, oddsId),
                    market.getMaxExposure(),
                    market.getCurrentExposure(),
                    market.getReservedExposure(),
                    market.getVersion());
        }
    }

    private void syncUserRedis(long tenantId, Long userId, String currency) {
        UserExposureEntity user = loadUserExposure(tenantId, userId, currency);
        if (user != null) {
            redisExecutor.syncFromDb(
                    ExposureRedisScript.userKey(tenantId, userId, currency),
                    user.getMaxExposure(),
                    user.getCurrentExposure(),
                    user.getReservedExposure(),
                    user.getVersion());
        }
    }

    private BigDecimal available(MarketExposureEntity entity, String redisKey) {
        if (entity == null) {
            return DEFAULT_MARKET_MAX;
        }
        return redisExecutor.availableFromRedis(redisKey,
                entity.getMaxExposure(),
                entity.getCurrentExposure(),
                entity.getReservedExposure());
    }

    private BigDecimal available(UserExposureEntity entity, String redisKey) {
        if (entity == null) {
            return resolveUserMax(resolveTenantId(null));
        }
        return redisExecutor.availableFromRedis(redisKey,
                entity.getMaxExposure(),
                entity.getCurrentExposure(),
                entity.getReservedExposure());
    }

    private BigDecimal resolveMarketMax(long tenantId, Long oddsId) {
        BigDecimal configured = limitConfigMapper.selectMaxExposure(tenantId, "MARKET", String.valueOf(oddsId));
        if (configured == null) {
            configured = limitConfigMapper.selectMaxExposure(tenantId, "GLOBAL", "MARKET_DEFAULT");
        }
        return configured != null ? configured : DEFAULT_MARKET_MAX;
    }

    private BigDecimal resolveUserMax(long tenantId) {
        BigDecimal configured = limitConfigMapper.selectMaxExposure(tenantId, "GLOBAL", "USER_DEFAULT");
        return configured != null ? configured : DEFAULT_USER_MAX;
    }

    private List<ExposureLegDTO> normalizeLegs(ExposureCheckRequest request) {
        if (request.getLegs() == null || request.getLegs().isEmpty()) {
            throw new BizException(ResultCodeEnum.PARAM_ERROR, "敞口校验缺少投注腿");
        }
        return ExposureLiabilityUtil.buildLegsWithFullAllocation(request);
    }

    private void validateRequest(ExposureCheckRequest request) {
        if (request == null || request.getUserId() == null) {
            throw new BizException(ResultCodeEnum.PARAM_ERROR, "敞口请求无效");
        }
        if (!StringUtils.hasText(request.getBizOrderNo())) {
            throw new BizException(ResultCodeEnum.PARAM_ERROR, "敞口请求缺少订单号");
        }
        if (!StringUtils.hasText(request.getIdempotentKey())) {
            throw new BizException(ResultCodeEnum.PARAM_ERROR, "敞口请求缺少幂等键");
        }
        if (request.getTotalLiability() == null || request.getTotalLiability().compareTo(BigDecimal.ZERO) <= 0) {
            throw new BizException(ResultCodeEnum.PARAM_ERROR, "敞口责任金额无效");
        }
    }

    private long resolveTenantId(ExposureCheckRequest request) {
        if (request != null && request.getTenantId() != null) {
            return request.getTenantId();
        }
        return TenantContext.getTenantId();
    }

    private String resolveCurrency(ExposureCheckRequest request) {
        return StringUtils.hasText(request.getCurrency()) ? request.getCurrency() : "CNY";
    }

    private ExposureReserveResult toReserveResult(ExposureReservationEntity entity, boolean duplicate) {
        return ExposureReserveResult.builder()
                .reservationNo(entity.getReservationNo())
                .bizOrderNo(entity.getBizOrderNo())
                .duplicate(duplicate)
                .totalLiability(entity.getTotalLiability())
                .state(entity.getState())
                .build();
    }

    private List<LegDetail> parseLegDetails(String json) {
        try {
            if (!StringUtils.hasText(json)) {
                return List.of();
            }
            List<Map<String, Object>> raw = objectMapper.readValue(json, new TypeReference<>() {
            });
            List<LegDetail> details = new ArrayList<>();
            for (Map<String, Object> row : raw) {
                Long oddsId = ((Number) row.get("oddsId")).longValue();
                BigDecimal liability = new BigDecimal(row.get("allocatedLiability").toString());
                details.add(new LegDetail(oddsId, liability));
            }
            return details;
        } catch (Exception ex) {
            log.error("parse leg details failed: {}", json, ex);
            return List.of();
        }
    }

    private record LegDetail(Long oddsId, BigDecimal liability) {
    }
}
