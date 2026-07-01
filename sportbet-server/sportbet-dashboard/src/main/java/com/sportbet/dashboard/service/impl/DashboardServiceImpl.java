package com.sportbet.dashboard.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sportbet.common.util.SnowflakeIdGenerator;
import com.sportbet.dashboard.domain.dto.DashboardQueryDTO;
import com.sportbet.dashboard.domain.entity.*;
import com.sportbet.dashboard.domain.vo.*;
import com.sportbet.dashboard.mapper.*;
import com.sportbet.dashboard.service.DashboardService;
import com.sportbet.dashboard.support.DashboardRedisCache;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class DashboardServiceImpl implements DashboardService {

    private static final Map<String, String> PRODUCT_LABELS = Map.of(
            "SPORT", "体育", "LOTTERY", "彩票", "PG", "PG", "PP", "PP",
            "AG", "AG", "CQ9", "CQ9", "JDB", "JDB", "LIVE", "真人", "SLOT", "电子");

    private final DashboardRealtimeMetricsMapper realtimeMapper;
    private final DashboardDailySnapshotMapper dailySnapshotMapper;
    private final DashboardProductMetricsMapper productMetricsMapper;
    private final DashboardRiskSnapshotMapper riskSnapshotMapper;
    private final DashboardFinancialSnapshotMapper financialSnapshotMapper;
    private final DashboardRedisCache redisCache;
    private final JdbcTemplate jdbcTemplate;
    private final SnowflakeIdGenerator snowflakeIdGenerator;
    private final ObjectMapper objectMapper;

    public DashboardServiceImpl(DashboardRealtimeMetricsMapper realtimeMapper,
                                  DashboardDailySnapshotMapper dailySnapshotMapper,
                                  DashboardProductMetricsMapper productMetricsMapper,
                                  DashboardRiskSnapshotMapper riskSnapshotMapper,
                                  DashboardFinancialSnapshotMapper financialSnapshotMapper,
                                  DashboardRedisCache redisCache,
                                  JdbcTemplate jdbcTemplate,
                                  SnowflakeIdGenerator snowflakeIdGenerator,
                                  ObjectMapper objectMapper) {
        this.realtimeMapper = realtimeMapper;
        this.dailySnapshotMapper = dailySnapshotMapper;
        this.productMetricsMapper = productMetricsMapper;
        this.riskSnapshotMapper = riskSnapshotMapper;
        this.financialSnapshotMapper = financialSnapshotMapper;
        this.redisCache = redisCache;
        this.jdbcTemplate = jdbcTemplate;
        this.snowflakeIdGenerator = snowflakeIdGenerator;
        this.objectMapper = objectMapper;
    }

    @Override
    public DashboardCockpitVO getCockpit(DashboardQueryDTO query) {
        DashboardCockpitVO cached = redisCache.getRealtime();
        if (cached != null) {
            cached.setTrend7d(buildTrend(7));
            cached.setTrend30d(buildTrend(30));
            if (cached.getRealtimeFeed() == null || cached.getRealtimeFeed().isEmpty()) {
                cached.setRealtimeFeed(redisCache.getFeed(20));
            }
            return cached;
        }
        return buildCockpit(query != null ? query : new DashboardQueryDTO());
    }

    @Override
    public void refreshRealtimeMetrics() {
        DashboardCockpitVO cockpit = buildCockpit(new DashboardQueryDTO());
        cockpit.setRealtimeFeed(redisCache.getFeed(20));
        redisCache.cacheRealtime(cockpit);
        redisCache.setOnlineUsers(cockpit.getKpi().getOnlineUsers() != null ? cockpit.getKpi().getOnlineUsers() : 0);
        collectRecentFeed();
    }

    private void persistRealtimeSnapshot(DashboardCockpitVO cockpit) {
        DashboardRealtimeMetricsEntity entity = new DashboardRealtimeMetricsEntity();
        entity.setId(snowflakeIdGenerator.nextId());
        entity.setSnapshotTime(LocalDateTime.now());
        DashboardKpiVO kpi = cockpit.getKpi();
        entity.setOnlineUsers(kpi.getOnlineUsers());
        entity.setNewUsersToday(kpi.getNewUsers());
        entity.setLoginUsersToday(kpi.getLoginUsers());
        entity.setActiveUsersToday(kpi.getActiveUsers());
        entity.setFirstRechargeToday(kpi.getFirstRechargeUsers());
        entity.setRechargeAmount(kpi.getRechargeAmount());
        entity.setWithdrawAmount(kpi.getWithdrawAmount());
        entity.setBetAmount(kpi.getBetAmount());
        entity.setValidBetAmount(kpi.getValidBetAmount());
        entity.setWinLossAmount(kpi.getWinLossAmount());
        entity.setGgrAmount(kpi.getGgrAmount());
        entity.setNetProfit(kpi.getNetProfit());
        try {
            entity.setMetricsJson(objectMapper.writeValueAsString(cockpit));
        } catch (Exception ignored) {
        }
        entity.setCreateTime(LocalDateTime.now());
        realtimeMapper.insert(entity);
    }

    @Override
    @Transactional
    public void aggregateBusinessData() {
        LocalDate today = LocalDate.now();
        DashboardCockpitVO cockpit = redisCache.getRealtime();
        if (cockpit == null) {
            cockpit = buildCockpit(new DashboardQueryDTO());
        }
        persistRealtimeSnapshot(cockpit);
        upsertProductMetrics(today);
        upsertRiskSnapshot(today);
        upsertFinancialSnapshot(today);
    }

    @Override
    @Transactional
    public int generateDailySnapshot(LocalDate date) {
        if (dailySnapshotMapper.selectCount(new LambdaQueryWrapper<DashboardDailySnapshotEntity>()
                .eq(DashboardDailySnapshotEntity::getStatDate, date)) > 0) {
            return 0;
        }
        LocalDateTime start = date.atStartOfDay();
        LocalDateTime end = date.plusDays(1).atStartOfDay();
        DashboardKpiVO kpi = computeKpi(start, end);

        DashboardDailySnapshotEntity snap = new DashboardDailySnapshotEntity();
        snap.setId(snowflakeIdGenerator.nextId());
        snap.setStatDate(date);
        snap.setNewUsers(kpi.getNewUsers());
        snap.setLoginUsers(kpi.getLoginUsers());
        snap.setActiveUsers(kpi.getActiveUsers());
        snap.setFirstRechargeUsers(kpi.getFirstRechargeUsers());
        snap.setRechargeAmount(kpi.getRechargeAmount());
        snap.setWithdrawAmount(kpi.getWithdrawAmount());
        snap.setBetAmount(kpi.getBetAmount());
        snap.setValidBetAmount(kpi.getValidBetAmount());
        snap.setWinLossAmount(kpi.getWinLossAmount());
        snap.setGgrAmount(kpi.getGgrAmount());
        snap.setNetProfit(kpi.getNetProfit());
        snap.setCreateTime(LocalDateTime.now());
        snap.setUpdateTime(LocalDateTime.now());
        dailySnapshotMapper.insert(snap);

        upsertProductMetrics(date);
        upsertRiskSnapshot(date);
        upsertFinancialSnapshot(date);
        return 1;
    }

    private DashboardCockpitVO buildCockpit(DashboardQueryDTO query) {
        LocalDateTime start = LocalDate.now().atStartOfDay();
        LocalDateTime end = LocalDateTime.now();

        DashboardCockpitVO vo = new DashboardCockpitVO();
        vo.setSnapshotTime(LocalDateTime.now());
        vo.setKpi(computeKpi(start, end));
        vo.setProducts(computeProducts(start, end));
        vo.setFinancialFlow(computeFinancialFlow(start, end));
        vo.setAgent(computeAgent());
        vo.setVip(computeVip(start, end));
        vo.setRisk(computeRisk());
        vo.setTrend7d(buildTrend(7));
        vo.setTrend30d(buildTrend(query.getTrendDays() != null && query.getTrendDays() == 30 ? 30 : 30));
        vo.setRealtimeFeed(redisCache.getFeed(20));
        return vo;
    }

    private DashboardKpiVO computeKpi(LocalDateTime start, LocalDateTime end) {
        DashboardKpiVO kpi = new DashboardKpiVO();
        kpi.setOnlineUsers(estimateOnlineUsers());
        kpi.setNewUsers(nvlInt(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM users WHERE created_at>=? AND created_at<?", Integer.class, start, end)));
        kpi.setLoginUsers(nvlInt(jdbcTemplate.queryForObject(
                "SELECT COUNT(DISTINCT user_id) FROM login_log WHERE login_at>=? AND login_at<?", Integer.class, start, end)));
        kpi.setActiveUsers(nvlInt(jdbcTemplate.queryForObject("""
                SELECT COUNT(DISTINCT uid) FROM (
                    SELECT user_id AS uid FROM bet_order WHERE created_at>=? AND created_at<?
                    UNION SELECT user_id FROM recharge_order WHERE paid_at>=? AND paid_at<? AND status=2
                    UNION SELECT user_id FROM third_game_bet_order WHERE bet_time>=? AND bet_time<?
                ) t
                """, Integer.class, start, end, start, end, start, end)));
        kpi.setFirstRechargeUsers(nvlInt(jdbcTemplate.queryForObject("""
                SELECT COUNT(*) FROM (
                    SELECT user_id, MIN(paid_at) AS first_paid FROM recharge_order WHERE status=2 GROUP BY user_id
                ) t WHERE first_paid>=? AND first_paid<?
                """, Integer.class, start, end)));

        BigDecimal fiatRecharge = nvl(jdbcTemplate.queryForObject(
                "SELECT COALESCE(SUM(amount),0) FROM recharge_order WHERE status=2 AND paid_at>=? AND paid_at<?",
                BigDecimal.class, start, end));
        BigDecimal usdtRecharge = nvl(jdbcTemplate.queryForObject(
                "SELECT COALESCE(SUM(amount),0) FROM usdt_recharge WHERE status=2 AND confirmed_at>=? AND confirmed_at<?",
                BigDecimal.class, start, end));
        kpi.setRechargeAmount(fiatRecharge.add(usdtRecharge));

        BigDecimal fiatWithdraw = nvl(jdbcTemplate.queryForObject(
                "SELECT COALESCE(SUM(amount),0) FROM withdraw_order WHERE status=3 AND paid_at>=? AND paid_at<?",
                BigDecimal.class, start, end));
        BigDecimal usdtWithdraw = nvl(jdbcTemplate.queryForObject(
                "SELECT COALESCE(SUM(amount),0) FROM usdt_withdraw WHERE status=3 AND updated_at>=? AND updated_at<?",
                BigDecimal.class, start, end));
        kpi.setWithdrawAmount(fiatWithdraw.add(usdtWithdraw));

        BigDecimal sportBet = nvl(jdbcTemplate.queryForObject(
                "SELECT COALESCE(SUM(total_stake),0) FROM bet_order WHERE created_at>=? AND created_at<?",
                BigDecimal.class, start, end));
        BigDecimal thirdBet = nvl(jdbcTemplate.queryForObject(
                "SELECT COALESCE(SUM(bet_amount),0) FROM third_game_bet_order WHERE bet_time>=? AND bet_time<?",
                BigDecimal.class, start, end));
        BigDecimal lotteryBet = nvl(jdbcTemplate.queryForObject(
                "SELECT COALESCE(SUM(amount),0) FROM lottery_order WHERE created_at>=? AND created_at<?",
                BigDecimal.class, start, end));
        kpi.setBetAmount(sportBet.add(thirdBet).add(lotteryBet));

        BigDecimal validBet = nvl(jdbcTemplate.queryForObject(
                "SELECT COALESCE(SUM(valid_bet_amount),0) FROM third_game_bet_order WHERE bet_time>=? AND bet_time<? AND order_status='SETTLED'",
                BigDecimal.class, start, end));
        kpi.setValidBetAmount(validBet.add(sportBet));

        BigDecimal sportGgr = nvl(jdbcTemplate.queryForObject(
                "SELECT COALESCE(SUM(total_stake-actual_win),0) FROM bet_order WHERE created_at>=? AND created_at<? AND status IN (2,3)",
                BigDecimal.class, start, end));
        BigDecimal thirdGgr = nvl(jdbcTemplate.queryForObject(
                "SELECT COALESCE(SUM(-win_loss_amount),0) FROM third_game_bet_order WHERE bet_time>=? AND bet_time<? AND order_status='SETTLED'",
                BigDecimal.class, start, end));
        kpi.setWinLossAmount(thirdGgr.negate().add(sportGgr.negate()));
        kpi.setGgrAmount(sportGgr.add(thirdGgr));

        BigDecimal rewardsOut = nvl(jdbcTemplate.queryForObject(
                "SELECT COALESCE(SUM(reward_amount),0) FROM reward_issue_record WHERE issued_at>=? AND issued_at<?",
                BigDecimal.class, start, end));
        kpi.setNetProfit(kpi.getGgrAmount().subtract(rewardsOut));
        return kpi;
    }

    private List<DashboardProductVO> computeProducts(LocalDateTime start, LocalDateTime end) {
        List<DashboardProductVO> list = new ArrayList<>();

        Map<String, Object> sport = jdbcTemplate.queryForMap("""
                SELECT COUNT(*) AS cnt, COALESCE(SUM(total_stake),0) AS bet,
                       COALESCE(SUM(actual_win),0) AS payout,
                       COALESCE(SUM(total_stake-actual_win),0) AS ggr
                FROM bet_order WHERE created_at>=? AND created_at<?
                """, start, end);
        list.add(buildProduct("SPORT", sport));

        Map<String, Object> lottery = jdbcTemplate.queryForMap("""
                SELECT COUNT(*) AS cnt, COALESCE(SUM(amount),0) AS bet,
                       COALESCE(SUM(prize_amount),0) AS payout,
                       COALESCE(SUM(amount-prize_amount),0) AS ggr
                FROM lottery_order WHERE created_at>=? AND created_at<?
                """, start, end);
        list.add(buildProduct("LOTTERY", lottery));

        List<Map<String, Object>> platforms = jdbcTemplate.queryForList("""
                SELECT game_platform AS platform, COUNT(*) AS cnt,
                       COALESCE(SUM(bet_amount),0) AS bet,
                       COALESCE(SUM(bet_amount+win_loss_amount),0) AS payout,
                       COALESCE(SUM(-win_loss_amount),0) AS ggr
                FROM third_game_bet_order WHERE bet_time>=? AND bet_time<? AND order_status='SETTLED'
                GROUP BY game_platform
                """, start, end);
        for (Map<String, Object> p : platforms) {
            DashboardProductVO vo = new DashboardProductVO();
            String type = String.valueOf(p.get("platform"));
            vo.setProductType(type);
            vo.setProductLabel(PRODUCT_LABELS.getOrDefault(type, type));
            vo.setBetCount(((Number) p.get("cnt")).intValue());
            vo.setBetAmount(new BigDecimal(String.valueOf(p.get("bet"))));
            vo.setPayoutAmount(new BigDecimal(String.valueOf(p.get("payout"))));
            vo.setGgrAmount(new BigDecimal(String.valueOf(p.get("ggr"))));
            list.add(vo);
        }
        return list;
    }

    private DashboardProductVO buildProduct(String type, Map<String, Object> row) {
        DashboardProductVO vo = new DashboardProductVO();
        vo.setProductType(type);
        vo.setProductLabel(PRODUCT_LABELS.getOrDefault(type, type));
        vo.setBetCount(((Number) row.get("cnt")).intValue());
        vo.setBetAmount(new BigDecimal(String.valueOf(row.get("bet"))));
        vo.setPayoutAmount(new BigDecimal(String.valueOf(row.get("payout"))));
        vo.setGgrAmount(new BigDecimal(String.valueOf(row.get("ggr"))));
        return vo;
    }

    private DashboardFinancialFlowVO computeFinancialFlow(LocalDateTime start, LocalDateTime end) {
        DashboardKpiVO kpi = computeKpi(start, end);
        DashboardFinancialFlowVO flow = new DashboardFinancialFlowVO();
        flow.setRechargeInflow(kpi.getRechargeAmount());
        flow.setWithdrawOutflow(kpi.getWithdrawAmount());
        flow.setThirdTransferIn(nvl(jdbcTemplate.queryForObject(
                "SELECT COALESCE(SUM(amount),0) FROM finance_transfer_record WHERE direction='IN' AND transfer_time>=? AND transfer_time<?",
                BigDecimal.class, start, end)));
        flow.setThirdTransferOut(nvl(jdbcTemplate.queryForObject(
                "SELECT COALESCE(SUM(amount),0) FROM finance_transfer_record WHERE direction='OUT' AND transfer_time>=? AND transfer_time<?",
                BigDecimal.class, start, end)));
        flow.setCommissionOut(nvl(jdbcTemplate.queryForObject(
                "SELECT COALESCE(SUM(commission_amount),0) FROM agent_commission_record WHERE status='ISSUED' AND issue_time>=? AND issue_time<?",
                BigDecimal.class, start, end)));
        flow.setVipRewardOut(nvl(jdbcTemplate.queryForObject(
                "SELECT COALESCE(SUM(reward_amount),0) FROM vip_reward_record WHERE status='ISSUED' AND issue_time>=? AND issue_time<?",
                BigDecimal.class, start, end)));
        flow.setActivityRewardOut(nvl(jdbcTemplate.queryForObject(
                "SELECT COALESCE(SUM(reward_amount),0) FROM reward_issue_record WHERE issued_at>=? AND issued_at<?",
                BigDecimal.class, start, end)));
        return flow;
    }

    private DashboardAgentVO computeAgent() {
        DashboardAgentVO vo = new DashboardAgentVO();
        vo.setAgentCount(nvlInt(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM agent_info", Integer.class)));
        vo.setTeamCount(nvlInt(jdbcTemplate.queryForObject("SELECT COUNT(DISTINCT user_id) FROM agent_relation", Integer.class)));
        LocalDateTime start = LocalDate.now().atStartOfDay();
        vo.setTodayNewAgents(nvlInt(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM agent_info WHERE created_at>=?", Integer.class, start)));
        vo.setTotalCommissionOut(nvl(jdbcTemplate.queryForObject(
                "SELECT COALESCE(SUM(commission_amount),0) FROM agent_commission_record WHERE status='ISSUED'", BigDecimal.class)));
        vo.setPendingCommission(nvl(jdbcTemplate.queryForObject(
                "SELECT COALESCE(SUM(commission_amount),0) FROM agent_commission_record WHERE status IN ('PENDING_AUDIT','PENDING_ISSUE')", BigDecimal.class)));
        return vo;
    }

    private DashboardVipVO computeVip(LocalDateTime start, LocalDateTime end) {
        DashboardVipVO vo = new DashboardVipVO();
        List<Map<String, Object>> levels = jdbcTemplate.queryForList(
                "SELECT level_code, COUNT(*) AS cnt FROM vip_user GROUP BY level_code ORDER BY level_code");
        Map<String, Integer> dist = new LinkedHashMap<>();
        List<DashboardVipVO.VipLevelItem> items = new ArrayList<>();
        for (Map<String, Object> row : levels) {
            String code = String.valueOf(row.get("level_code"));
            int cnt = ((Number) row.get("cnt")).intValue();
            dist.put(code, cnt);
            DashboardVipVO.VipLevelItem item = new DashboardVipVO.VipLevelItem();
            item.setLevelCode(code);
            item.setCount(cnt);
            items.add(item);
        }
        vo.setLevelDistribution(dist);
        vo.setLevels(items);
        vo.setTodayUpgradeCount(nvlInt(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM vip_growth_record WHERE before_level!=after_level AND create_time>=? AND create_time<?",
                Integer.class, start, end)));
        vo.setRewardIssuedAmount(nvl(jdbcTemplate.queryForObject(
                "SELECT COALESCE(SUM(reward_amount),0) FROM vip_reward_record WHERE status='ISSUED' AND issue_time>=? AND issue_time<?",
                BigDecimal.class, start, end)));
        vo.setPendingClaimAmount(nvl(jdbcTemplate.queryForObject(
                "SELECT COALESCE(SUM(reward_amount),0) FROM vip_reward_record WHERE status='PENDING_CLAIM'", BigDecimal.class)));
        return vo;
    }

    private DashboardRiskVO computeRisk() {
        DashboardRiskVO vo = new DashboardRiskVO();
        vo.setRiskUserCount(nvlInt(jdbcTemplate.queryForObject(
                "SELECT COUNT(DISTINCT user_id) FROM finance_risk_monitor WHERE status IN ('PENDING','CONFIRMED','FROZEN')", Integer.class)));
        vo.setFrozenUserCount(nvlInt(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM users WHERE status=0", Integer.class)));
        vo.setAbnormalTxCount(nvlInt(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM finance_risk_monitor WHERE risk_type='ABNORMAL_TURNOVER' AND create_time>=DATE_SUB(NOW(), INTERVAL 1 DAY)", Integer.class)));
        vo.setLargeTxCount(nvlInt(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM finance_risk_monitor WHERE risk_type IN ('LARGE_RECHARGE','LARGE_WITHDRAW') AND create_time>=DATE_SUB(NOW(), INTERVAL 1 DAY)", Integer.class)));
        vo.setArbitrageCount(nvlInt(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM finance_risk_monitor WHERE risk_type IN ('ARBITRAGE','CYCLE_RW','HEDGE_BET') AND create_time>=DATE_SUB(NOW(), INTERVAL 1 DAY)", Integer.class)));
        vo.setScoreSafe(nvlInt(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM finance_risk_monitor WHERE risk_score<30", Integer.class)));
        vo.setScoreLow(nvlInt(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM finance_risk_monitor WHERE risk_score>=30 AND risk_score<60", Integer.class)));
        vo.setScoreMid(nvlInt(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM finance_risk_monitor WHERE risk_score>=60 AND risk_score<80", Integer.class)));
        vo.setScoreHigh(nvlInt(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM finance_risk_monitor WHERE risk_score>=80", Integer.class)));
        return vo;
    }

    private DashboardTrendVO buildTrend(int days) {
        LocalDate end = LocalDate.now();
        LocalDate start = end.minusDays(days - 1);
        List<DashboardDailySnapshotEntity> snaps = dailySnapshotMapper.selectList(
                new LambdaQueryWrapper<DashboardDailySnapshotEntity>()
                        .ge(DashboardDailySnapshotEntity::getStatDate, start)
                        .le(DashboardDailySnapshotEntity::getStatDate, end)
                        .orderByAsc(DashboardDailySnapshotEntity::getStatDate));

        Map<LocalDate, DashboardDailySnapshotEntity> map = snaps.stream()
                .collect(Collectors.toMap(DashboardDailySnapshotEntity::getStatDate, s -> s, (a, b) -> a));

        DashboardTrendVO trend = new DashboardTrendVO();
        List<String> dates = new ArrayList<>();
        List<BigDecimal> recharge = new ArrayList<>();
        List<BigDecimal> withdraw = new ArrayList<>();
        List<BigDecimal> ggr = new ArrayList<>();
        List<Integer> active = new ArrayList<>();
        List<BigDecimal> bet = new ArrayList<>();

        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("MM-dd");
        for (LocalDate d = start; !d.isAfter(end); d = d.plusDays(1)) {
            dates.add(d.format(fmt));
            DashboardDailySnapshotEntity s = map.get(d);
            recharge.add(s != null ? s.getRechargeAmount() : BigDecimal.ZERO);
            withdraw.add(s != null ? s.getWithdrawAmount() : BigDecimal.ZERO);
            ggr.add(s != null ? s.getGgrAmount() : BigDecimal.ZERO);
            active.add(s != null ? s.getActiveUsers() : 0);
            bet.add(s != null ? s.getBetAmount() : BigDecimal.ZERO);
        }
        trend.setDates(dates);
        trend.setRechargeTrend(recharge);
        trend.setWithdrawTrend(withdraw);
        trend.setGgrTrend(ggr);
        trend.setActiveUserTrend(active);
        trend.setBetTrend(bet);

        LocalDate today = LocalDate.now();
        List<DashboardProductMetricsEntity> products = productMetricsMapper.selectList(
                new LambdaQueryWrapper<DashboardProductMetricsEntity>()
                        .eq(DashboardProductMetricsEntity::getStatDate, today));
        if (products.isEmpty()) {
            LocalDateTime dayStart = today.atStartOfDay();
            trend.setProductGgrCompare(computeProducts(dayStart, LocalDateTime.now()));
        } else {
            trend.setProductGgrCompare(products.stream().map(p -> {
                DashboardProductVO vo = new DashboardProductVO();
                vo.setProductType(p.getProductType());
                vo.setProductLabel(PRODUCT_LABELS.getOrDefault(p.getProductType(), p.getProductType()));
                vo.setGgrAmount(p.getGgrAmount());
                vo.setBetAmount(p.getBetAmount());
                return vo;
            }).collect(Collectors.toList()));
        }
        return trend;
    }

    private void upsertProductMetrics(LocalDate date) {
        LocalDateTime start = date.atStartOfDay();
        LocalDateTime end = date.plusDays(1).atStartOfDay();
        for (DashboardProductVO p : computeProducts(start, end)) {
            DashboardProductMetricsEntity existing = productMetricsMapper.selectOne(
                    new LambdaQueryWrapper<DashboardProductMetricsEntity>()
                            .eq(DashboardProductMetricsEntity::getStatDate, date)
                            .eq(DashboardProductMetricsEntity::getProductType, p.getProductType()));
            if (existing == null) {
                existing = new DashboardProductMetricsEntity();
                existing.setId(snowflakeIdGenerator.nextId());
                existing.setStatDate(date);
                existing.setProductType(p.getProductType());
                existing.setCreateTime(LocalDateTime.now());
            }
            existing.setBetCount(p.getBetCount());
            existing.setBetAmount(p.getBetAmount());
            existing.setPayoutAmount(p.getPayoutAmount());
            existing.setGgrAmount(p.getGgrAmount());
            if (productMetricsMapper.selectById(existing.getId()) == null) {
                productMetricsMapper.insert(existing);
            } else {
                productMetricsMapper.updateById(existing);
            }
        }
    }

    private void upsertRiskSnapshot(LocalDate date) {
        DashboardRiskVO risk = computeRisk();
        DashboardRiskSnapshotEntity e = riskSnapshotMapper.selectOne(
                new LambdaQueryWrapper<DashboardRiskSnapshotEntity>().eq(DashboardRiskSnapshotEntity::getStatDate, date));
        if (e == null) {
            e = new DashboardRiskSnapshotEntity();
            e.setId(snowflakeIdGenerator.nextId());
            e.setStatDate(date);
            e.setCreateTime(LocalDateTime.now());
        }
        e.setRiskUserCount(risk.getRiskUserCount());
        e.setFrozenUserCount(risk.getFrozenUserCount());
        e.setAbnormalTxCount(risk.getAbnormalTxCount());
        e.setLargeTxCount(risk.getLargeTxCount());
        e.setArbitrageCount(risk.getArbitrageCount());
        e.setScoreSafe(risk.getScoreSafe());
        e.setScoreLow(risk.getScoreLow());
        e.setScoreMid(risk.getScoreMid());
        e.setScoreHigh(risk.getScoreHigh());
        if (riskSnapshotMapper.selectById(e.getId()) == null) riskSnapshotMapper.insert(e);
        else riskSnapshotMapper.updateById(e);
    }

    private void upsertFinancialSnapshot(LocalDate date) {
        DashboardFinancialFlowVO flow = computeFinancialFlow(date.atStartOfDay(), date.plusDays(1).atStartOfDay());
        DashboardFinancialSnapshotEntity e = financialSnapshotMapper.selectOne(
                new LambdaQueryWrapper<DashboardFinancialSnapshotEntity>().eq(DashboardFinancialSnapshotEntity::getStatDate, date));
        if (e == null) {
            e = new DashboardFinancialSnapshotEntity();
            e.setId(snowflakeIdGenerator.nextId());
            e.setStatDate(date);
            e.setCreateTime(LocalDateTime.now());
        }
        e.setRechargeInflow(flow.getRechargeInflow());
        e.setWithdrawOutflow(flow.getWithdrawOutflow());
        e.setThirdTransferIn(flow.getThirdTransferIn());
        e.setThirdTransferOut(flow.getThirdTransferOut());
        e.setCommissionOut(flow.getCommissionOut());
        e.setVipRewardOut(flow.getVipRewardOut());
        e.setActivityRewardOut(flow.getActivityRewardOut());
        if (financialSnapshotMapper.selectById(e.getId()) == null) financialSnapshotMapper.insert(e);
        else financialSnapshotMapper.updateById(e);
    }

    private void collectRecentFeed() {
        List<Map<String, Object>> recharges = jdbcTemplate.queryForList(
                "SELECT user_id, amount, paid_at FROM recharge_order WHERE status=2 AND paid_at>=DATE_SUB(NOW(), INTERVAL 5 MINUTE) ORDER BY paid_at DESC LIMIT 5");
        for (Map<String, Object> r : recharges) {
            DashboardFeedItemVO item = new DashboardFeedItemVO();
            item.setEventType("RECHARGE");
            item.setEventLabel("充值");
            item.setUserId(((Number) r.get("user_id")).longValue());
            item.setAmount(new BigDecimal(String.valueOf(r.get("amount"))));
            item.setEventTime(((java.sql.Timestamp) r.get("paid_at")).toLocalDateTime());
            item.setAlert(item.getAmount().compareTo(new BigDecimal("10000")) >= 0);
            redisCache.pushFeed(item);
        }
        List<Map<String, Object>> withdraws = jdbcTemplate.queryForList(
                "SELECT user_id, amount, created_at FROM withdraw_order WHERE created_at>=DATE_SUB(NOW(), INTERVAL 5 MINUTE) ORDER BY created_at DESC LIMIT 5");
        for (Map<String, Object> w : withdraws) {
            DashboardFeedItemVO item = new DashboardFeedItemVO();
            item.setEventType("WITHDRAW");
            item.setEventLabel("提现");
            item.setUserId(((Number) w.get("user_id")).longValue());
            item.setAmount(new BigDecimal(String.valueOf(w.get("amount"))));
            item.setEventTime(((java.sql.Timestamp) w.get("created_at")).toLocalDateTime());
            item.setAlert(item.getAmount().compareTo(new BigDecimal("5000")) >= 0);
            redisCache.pushFeed(item);
        }
        List<Map<String, Object>> bets = jdbcTemplate.queryForList(
                "SELECT user_id, username, bet_amount, bet_time FROM third_game_bet_order WHERE bet_time>=DATE_SUB(NOW(), INTERVAL 2 MINUTE) ORDER BY bet_time DESC LIMIT 8");
        for (Map<String, Object> b : bets) {
            DashboardFeedItemVO item = new DashboardFeedItemVO();
            item.setEventType("BET");
            item.setEventLabel("投注");
            item.setUserId(((Number) b.get("user_id")).longValue());
            item.setUsername(String.valueOf(b.get("username")));
            item.setAmount(new BigDecimal(String.valueOf(b.get("bet_amount"))));
            item.setEventTime(((java.sql.Timestamp) b.get("bet_time")).toLocalDateTime());
            item.setAlert(false);
            redisCache.pushFeed(item);
        }
    }

    private int estimateOnlineUsers() {
        int cached = redisCache.getOnlineUsers();
        if (cached > 0) return cached;
        return nvlInt(jdbcTemplate.queryForObject(
                "SELECT COUNT(DISTINCT user_id) FROM login_log WHERE login_at>=DATE_SUB(NOW(), INTERVAL 30 MINUTE)", Integer.class));
    }

    private BigDecimal nvl(BigDecimal v) { return v != null ? v : BigDecimal.ZERO; }
    private int nvlInt(Integer v) { return v != null ? v : 0; }
}
