package com.sportbet.risk.limit.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.sportbet.common.enums.ResultCodeEnum;
import com.sportbet.common.tenant.TenantContext;
import com.sportbet.risk.limit.domain.dto.LimitCheckRequest;
import com.sportbet.risk.limit.domain.dto.LimitCheckResult;
import com.sportbet.risk.limit.domain.entity.LeagueLimitConfigEntity;
import com.sportbet.risk.limit.domain.entity.MarketLimitConfigEntity;
import com.sportbet.risk.limit.domain.entity.MatchLimitConfigEntity;
import com.sportbet.risk.limit.domain.entity.UserLimitConfigEntity;
import com.sportbet.risk.limit.domain.entity.VipTierLimitConfigEntity;
import com.sportbet.risk.limit.mapper.LeagueLimitConfigMapper;
import com.sportbet.risk.limit.mapper.MarketLimitConfigMapper;
import com.sportbet.risk.limit.mapper.MatchLimitConfigMapper;
import com.sportbet.risk.limit.mapper.UserLimitConfigMapper;
import com.sportbet.risk.limit.mapper.VipTierLimitConfigMapper;
import com.sportbet.risk.limit.service.LimitEngineService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Slf4j
@Service
public class LimitEngineServiceImpl implements LimitEngineService {

    private static final String DEFAULT_CURRENCY = "CNY";
    private static final String DEFAULT_VIP_TIER = "VIP0";

    private final UserLimitConfigMapper userLimitConfigMapper;
    private final VipTierLimitConfigMapper vipTierLimitConfigMapper;
    private final MatchLimitConfigMapper matchLimitConfigMapper;
    private final MarketLimitConfigMapper marketLimitConfigMapper;
    private final LeagueLimitConfigMapper leagueLimitConfigMapper;
    private final JdbcTemplate jdbcTemplate;

    public LimitEngineServiceImpl(UserLimitConfigMapper userLimitConfigMapper,
                                  VipTierLimitConfigMapper vipTierLimitConfigMapper,
                                  MatchLimitConfigMapper matchLimitConfigMapper,
                                  MarketLimitConfigMapper marketLimitConfigMapper,
                                  LeagueLimitConfigMapper leagueLimitConfigMapper,
                                  JdbcTemplate jdbcTemplate) {
        this.userLimitConfigMapper = userLimitConfigMapper;
        this.vipTierLimitConfigMapper = vipTierLimitConfigMapper;
        this.matchLimitConfigMapper = matchLimitConfigMapper;
        this.marketLimitConfigMapper = marketLimitConfigMapper;
        this.leagueLimitConfigMapper = leagueLimitConfigMapper;
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public LimitCheckResult checkBetLimits(LimitCheckRequest request) {
        if (request == null || request.getUserId() == null) {
            return LimitCheckResult.reject(ResultCodeEnum.PARAM_ERROR.name(), "用户ID不能为空");
        }
        if (request.getStake() == null || request.getStake().compareTo(BigDecimal.ZERO) <= 0) {
            return LimitCheckResult.reject(ResultCodeEnum.PARAM_ERROR.name(), "投注金额无效");
        }

        String currency = StringUtils.hasText(request.getCurrency()) ? request.getCurrency() : DEFAULT_CURRENCY;
        boolean parlay = Boolean.TRUE.equals(request.getParlay());
        BigDecimal potentialPayout = request.getPotentialPayout() != null
                ? request.getPotentialPayout() : request.getStake();
        long tenantId = TenantContext.getTenantId();

        EffectiveLimits limits = resolveEffectiveLimits(tenantId, request.getUserId(), currency);

        LimitCheckResult userResult = checkUserLimits(request, parlay, limits);
        if (!userResult.isAllowed()) {
            return userResult;
        }

        if (!CollectionUtils.isEmpty(request.getMatchIds())) {
            for (Long matchId : request.getMatchIds()) {
                LimitCheckResult matchResult = checkMatchLimit(tenantId, matchId, potentialPayout);
                if (!matchResult.isAllowed()) {
                    return matchResult;
                }
            }
        }

        if (!CollectionUtils.isEmpty(request.getOddsIds())) {
            for (Long oddsId : request.getOddsIds()) {
                LimitCheckResult marketResult = checkMarketLimit(tenantId, oddsId, potentialPayout);
                if (!marketResult.isAllowed()) {
                    return marketResult;
                }
            }
        }

        if (!CollectionUtils.isEmpty(request.getLeagueIds())) {
            for (Long leagueId : request.getLeagueIds()) {
                LimitCheckResult leagueResult = checkLeagueLimit(tenantId, leagueId,
                        request.getMatchIds(), potentialPayout);
                if (!leagueResult.isAllowed()) {
                    return leagueResult;
                }
            }
        }

        return LimitCheckResult.allow();
    }

    private LimitCheckResult checkUserLimits(LimitCheckRequest request, boolean parlay, EffectiveLimits limits) {
        BigDecimal stake = request.getStake();

        BigDecimal singleLimit = parlay ? limits.singleParlayLimit : limits.singleBetLimit;
        if (singleLimit != null && stake.compareTo(singleLimit) > 0) {
            return LimitCheckResult.reject(ResultCodeEnum.BET_LIMIT_EXCEEDED.name(),
                    parlay ? "超过单注串关限额" : "超过单注限额");
        }

        BigDecimal dailyBet = queryDailyBetAmount(request.getUserId());
        if (limits.dailyBetLimit != null
                && dailyBet.add(stake).compareTo(limits.dailyBetLimit) > 0) {
            return LimitCheckResult.reject(ResultCodeEnum.BET_LIMIT_EXCEEDED.name(), "超过每日投注限额");
        }

        BigDecimal dailyLoss = queryDailyLossAmount(request.getUserId());
        BigDecimal potentialLoss = request.getPotentialPayout() != null
                ? request.getPotentialPayout().subtract(stake) : stake;
        if (limits.dailyLossLimit != null
                && dailyLoss.add(potentialLoss).compareTo(limits.dailyLossLimit) > 0) {
            return LimitCheckResult.reject(ResultCodeEnum.BET_LIMIT_EXCEEDED.name(), "超过每日亏损限额");
        }

        if (limits.dailyProfitLimit != null) {
            BigDecimal dailyProfit = queryDailyProfitAmount(request.getUserId());
            BigDecimal potentialProfit = request.getPotentialPayout() != null
                    ? request.getPotentialPayout().subtract(stake) : BigDecimal.ZERO;
            if (dailyProfit.add(potentialProfit).compareTo(limits.dailyProfitLimit) > 0) {
                return LimitCheckResult.reject(ResultCodeEnum.BET_LIMIT_EXCEEDED.name(), "超过每日盈利限额");
            }
        }

        return LimitCheckResult.allow();
    }

    private LimitCheckResult checkMatchLimit(long tenantId, Long matchId, BigDecimal potentialPayout) {
        MatchLimitConfigEntity config = matchLimitConfigMapper.selectOne(
                new LambdaQueryWrapper<MatchLimitConfigEntity>()
                        .eq(MatchLimitConfigEntity::getTenantId, tenantId)
                        .eq(MatchLimitConfigEntity::getMatchId, matchId)
                        .eq(MatchLimitConfigEntity::getStatus, 1)
                        .last("LIMIT 1"));
        if (config == null) {
            return LimitCheckResult.allow();
        }

        BigDecimal currentExposure = queryMatchExposure(tenantId, matchId);
        if (config.getMatchMaxExposure() != null
                && currentExposure.add(potentialPayout).compareTo(config.getMatchMaxExposure()) > 0) {
            return LimitCheckResult.reject(ResultCodeEnum.BET_LIMIT_EXCEEDED.name(),
                    "赛事敞口超限 matchId=" + matchId);
        }
        if (config.getMatchMaxPayout() != null
                && currentExposure.add(potentialPayout).compareTo(config.getMatchMaxPayout()) > 0) {
            return LimitCheckResult.reject(ResultCodeEnum.BET_LIMIT_EXCEEDED.name(),
                    "赛事赔付超限 matchId=" + matchId);
        }
        return LimitCheckResult.allow();
    }

    private LimitCheckResult checkMarketLimit(long tenantId, Long oddsId, BigDecimal potentialPayout) {
        MarketLimitConfigEntity config = marketLimitConfigMapper.selectOne(
                new LambdaQueryWrapper<MarketLimitConfigEntity>()
                        .eq(MarketLimitConfigEntity::getTenantId, tenantId)
                        .eq(MarketLimitConfigEntity::getOddsId, oddsId)
                        .eq(MarketLimitConfigEntity::getStatus, 1)
                        .last("LIMIT 1"));
        if (config == null) {
            return LimitCheckResult.allow();
        }

        BigDecimal currentExposure = queryMarketExposure(tenantId, oddsId);
        if (config.getMarketMaxExposure() != null
                && currentExposure.add(potentialPayout).compareTo(config.getMarketMaxExposure()) > 0) {
            return LimitCheckResult.reject(ResultCodeEnum.BET_LIMIT_EXCEEDED.name(),
                    "盘口敞口超限 oddsId=" + oddsId);
        }
        if (config.getMarketMaxPayout() != null
                && currentExposure.add(potentialPayout).compareTo(config.getMarketMaxPayout()) > 0) {
            return LimitCheckResult.reject(ResultCodeEnum.BET_LIMIT_EXCEEDED.name(),
                    "盘口赔付超限 oddsId=" + oddsId);
        }
        return LimitCheckResult.allow();
    }

    private LimitCheckResult checkLeagueLimit(long tenantId, Long leagueId, List<Long> matchIds,
                                              BigDecimal potentialPayout) {
        LeagueLimitConfigEntity config = leagueLimitConfigMapper.selectOne(
                new LambdaQueryWrapper<LeagueLimitConfigEntity>()
                        .eq(LeagueLimitConfigEntity::getTenantId, tenantId)
                        .eq(LeagueLimitConfigEntity::getLeagueId, leagueId)
                        .eq(LeagueLimitConfigEntity::getStatus, 1)
                        .last("LIMIT 1"));
        if (config == null) {
            return LimitCheckResult.allow();
        }

        BigDecimal currentExposure = queryLeagueExposure(tenantId, leagueId, matchIds);
        if (config.getLeagueMaxExposure() != null
                && currentExposure.add(potentialPayout).compareTo(config.getLeagueMaxExposure()) > 0) {
            return LimitCheckResult.reject(ResultCodeEnum.BET_LIMIT_EXCEEDED.name(),
                    "联赛敞口超限 leagueId=" + leagueId);
        }
        if (config.getLeagueMaxPayout() != null
                && currentExposure.add(potentialPayout).compareTo(config.getLeagueMaxPayout()) > 0) {
            return LimitCheckResult.reject(ResultCodeEnum.BET_LIMIT_EXCEEDED.name(),
                    "联赛赔付超限 leagueId=" + leagueId);
        }
        return LimitCheckResult.allow();
    }

    private EffectiveLimits resolveEffectiveLimits(long tenantId, Long userId, String currency) {
        UserLimitConfigEntity userConfig = userLimitConfigMapper.selectOne(
                new LambdaQueryWrapper<UserLimitConfigEntity>()
                        .eq(UserLimitConfigEntity::getTenantId, tenantId)
                        .eq(UserLimitConfigEntity::getUserId, userId)
                        .eq(UserLimitConfigEntity::getCurrency, currency)
                        .eq(UserLimitConfigEntity::getStatus, 1)
                        .last("LIMIT 1"));

        if (userConfig != null) {
            return EffectiveLimits.fromUser(userConfig);
        }

        String vipTier = resolveVipTier(userId);
        VipTierLimitConfigEntity vipConfig = vipTierLimitConfigMapper.selectOne(
                new LambdaQueryWrapper<VipTierLimitConfigEntity>()
                        .eq(VipTierLimitConfigEntity::getTenantId, tenantId)
                        .eq(VipTierLimitConfigEntity::getVipTier, vipTier)
                        .eq(VipTierLimitConfigEntity::getStatus, 1)
                        .last("LIMIT 1"));

        if (vipConfig != null) {
            return EffectiveLimits.fromVip(vipConfig);
        }

        VipTierLimitConfigEntity globalDefault = vipTierLimitConfigMapper.selectOne(
                new LambdaQueryWrapper<VipTierLimitConfigEntity>()
                        .eq(VipTierLimitConfigEntity::getTenantId, tenantId)
                        .eq(VipTierLimitConfigEntity::getVipTier, DEFAULT_VIP_TIER)
                        .eq(VipTierLimitConfigEntity::getStatus, 1)
                        .last("LIMIT 1"));
        if (globalDefault != null) {
            return EffectiveLimits.fromVip(globalDefault);
        }

        return EffectiveLimits.fallback();
    }

    private String resolveVipTier(Long userId) {
        try {
            String levelCode = jdbcTemplate.queryForObject(
                    "SELECT level_code FROM vip_user WHERE user_id = ? LIMIT 1",
                    String.class, userId);
            if (StringUtils.hasText(levelCode)) {
                String normalized = levelCode.trim().toUpperCase();
                if (normalized.startsWith("VIP")) {
                    return normalized;
                }
                return "VIP" + normalized;
            }
        } catch (Exception ignored) {
        }
        return DEFAULT_VIP_TIER;
    }

    private BigDecimal queryDailyBetAmount(Long userId) {
        BigDecimal single = jdbcTemplate.queryForObject("""
                SELECT COALESCE(SUM(total_stake), 0) FROM bet_order
                WHERE user_id = ? AND created_at >= CURDATE() AND status IN (0, 1, 2)
                """, BigDecimal.class, userId);
        BigDecimal parlay = jdbcTemplate.queryForObject("""
                SELECT COALESCE(SUM(stake_amount), 0) FROM sport_parlay_order
                WHERE user_id = ? AND created_at >= CURDATE()
                  AND status IN ('PENDING', 'ACCEPTED', 'SETTLED')
                """, BigDecimal.class, userId);
        return nullToZero(single).add(nullToZero(parlay));
    }

    private BigDecimal queryDailyLossAmount(Long userId) {
        BigDecimal singleLoss = jdbcTemplate.queryForObject("""
                SELECT COALESCE(SUM(
                    CASE WHEN settle_result = 'LOSE' OR (status = 2 AND actual_win < total_stake)
                    THEN total_stake - COALESCE(actual_win, 0) ELSE 0 END
                ), 0) FROM bet_order
                WHERE user_id = ? AND created_at >= CURDATE()
                """, BigDecimal.class, userId);
        BigDecimal parlayLoss = jdbcTemplate.queryForObject("""
                SELECT COALESCE(SUM(
                    CASE WHEN settle_status = 'LOSE' OR (status = 'SETTLED' AND actual_win < stake_amount)
                    THEN stake_amount - COALESCE(actual_win, 0) ELSE 0 END
                ), 0) FROM sport_parlay_order
                WHERE user_id = ? AND created_at >= CURDATE()
                """, BigDecimal.class, userId);
        return nullToZero(singleLoss).add(nullToZero(parlayLoss));
    }

    private BigDecimal queryDailyProfitAmount(Long userId) {
        BigDecimal singleProfit = jdbcTemplate.queryForObject("""
                SELECT COALESCE(SUM(
                    CASE WHEN settle_result = 'WIN' OR (status = 2 AND actual_win > total_stake)
                    THEN COALESCE(actual_win, 0) - total_stake ELSE 0 END
                ), 0) FROM bet_order
                WHERE user_id = ? AND created_at >= CURDATE()
                """, BigDecimal.class, userId);
        BigDecimal parlayProfit = jdbcTemplate.queryForObject("""
                SELECT COALESCE(SUM(
                    CASE WHEN settle_status = 'WIN' OR (status = 'SETTLED' AND actual_win > stake_amount)
                    THEN COALESCE(actual_win, 0) - stake_amount ELSE 0 END
                ), 0) FROM sport_parlay_order
                WHERE user_id = ? AND created_at >= CURDATE()
                """, BigDecimal.class, userId);
        return nullToZero(singleProfit).add(nullToZero(parlayProfit));
    }

    private BigDecimal queryMatchExposure(long tenantId, Long matchId) {
        BigDecimal exposure = jdbcTemplate.queryForObject("""
                SELECT COALESCE(SUM(current_exposure + reserved_exposure), 0)
                FROM market_exposure WHERE tenant_id = ? AND match_id = ?
                """, BigDecimal.class, tenantId, matchId);
        return nullToZero(exposure);
    }

    private BigDecimal queryMarketExposure(long tenantId, Long oddsId) {
        BigDecimal exposure = jdbcTemplate.queryForObject("""
                SELECT COALESCE(current_exposure + reserved_exposure, 0)
                FROM market_exposure WHERE tenant_id = ? AND odds_id = ? LIMIT 1
                """, BigDecimal.class, tenantId, oddsId);
        return nullToZero(exposure);
    }

    private BigDecimal queryLeagueExposure(long tenantId, Long leagueId, List<Long> matchIds) {
        if (!CollectionUtils.isEmpty(matchIds)) {
            String placeholders = matchIds.stream().map(id -> "?").reduce((a, b) -> a + "," + b).orElse("?");
            Object[] params = new Object[matchIds.size() + 1];
            params[0] = tenantId;
            for (int i = 0; i < matchIds.size(); i++) {
                params[i + 1] = matchIds.get(i);
            }
            BigDecimal exposure = jdbcTemplate.queryForObject(
                    "SELECT COALESCE(SUM(current_exposure + reserved_exposure), 0) "
                            + "FROM market_exposure WHERE tenant_id = ? AND match_id IN (" + placeholders + ")",
                    BigDecimal.class, params);
            return nullToZero(exposure);
        }
        BigDecimal exposure = jdbcTemplate.queryForObject("""
                SELECT COALESCE(SUM(me.current_exposure + me.reserved_exposure), 0)
                FROM market_exposure me
                WHERE me.tenant_id = ?
                """, BigDecimal.class, tenantId);
        return nullToZero(exposure);
    }

    private BigDecimal nullToZero(BigDecimal value) {
        return value != null ? value : BigDecimal.ZERO;
    }

    private static final class EffectiveLimits {
        private final BigDecimal dailyBetLimit;
        private final BigDecimal dailyLossLimit;
        private final BigDecimal dailyProfitLimit;
        private final BigDecimal singleBetLimit;
        private final BigDecimal singleParlayLimit;

        private EffectiveLimits(BigDecimal dailyBetLimit, BigDecimal dailyLossLimit,
                                BigDecimal dailyProfitLimit, BigDecimal singleBetLimit,
                                BigDecimal singleParlayLimit) {
            this.dailyBetLimit = dailyBetLimit;
            this.dailyLossLimit = dailyLossLimit;
            this.dailyProfitLimit = dailyProfitLimit;
            this.singleBetLimit = singleBetLimit;
            this.singleParlayLimit = singleParlayLimit;
        }

        static EffectiveLimits fromUser(UserLimitConfigEntity entity) {
            return new EffectiveLimits(entity.getDailyBetLimit(), entity.getDailyLossLimit(),
                    entity.getDailyProfitLimit(), entity.getSingleBetLimit(), entity.getSingleParlayLimit());
        }

        static EffectiveLimits fromVip(VipTierLimitConfigEntity entity) {
            return new EffectiveLimits(entity.getDailyBetLimit(), entity.getDailyLossLimit(),
                    entity.getDailyProfitLimit(), entity.getSingleBetLimit(), entity.getSingleParlayLimit());
        }

        static EffectiveLimits fallback() {
            return new EffectiveLimits(
                    new BigDecimal("10000.0000"),
                    new BigDecimal("5000.0000"),
                    new BigDecimal("20000.0000"),
                    new BigDecimal("500.0000"),
                    new BigDecimal("200.0000"));
        }
    }
}
