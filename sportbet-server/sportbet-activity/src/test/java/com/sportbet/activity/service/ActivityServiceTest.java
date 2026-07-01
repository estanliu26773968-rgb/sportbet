package com.sportbet.activity.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sportbet.activity.domain.dto.ClaimRewardDTO;
import com.sportbet.activity.domain.dto.RewardQueryDTO;
import com.sportbet.activity.domain.dto.SignupDTO;
import com.sportbet.activity.domain.entity.ActivityConfig;
import com.sportbet.activity.domain.entity.ActivityRecord;
import com.sportbet.activity.domain.entity.CheckInRecord;
import com.sportbet.activity.domain.entity.RewardRecord;
import com.sportbet.activity.domain.entity.TurnoverStatistics;
import com.sportbet.activity.domain.enums.ActivityRecordStatus;
import com.sportbet.activity.domain.enums.ActivityStatus;
import com.sportbet.activity.domain.enums.ActivityType;
import com.sportbet.activity.domain.enums.RewardStatus;
import com.sportbet.activity.domain.enums.TurnoverSource;
import com.sportbet.activity.mapper.ActivityConfigMapper;
import com.sportbet.activity.mapper.ActivityRechargeMapper;
import com.sportbet.activity.mapper.ActivityRecordMapper;
import com.sportbet.activity.mapper.CheckInRecordMapper;
import com.sportbet.activity.mapper.RewardRecordMapper;
import com.sportbet.activity.mapper.TurnoverStatisticsMapper;
import com.sportbet.activity.mq.ActivityMqProducer;
import com.sportbet.activity.properties.ActivityProperties;
import com.sportbet.activity.service.impl.ActivityServiceImpl;
import com.sportbet.activity.util.ActivityRulesParser;
import com.sportbet.common.enums.ResultCodeEnum;
import com.sportbet.common.exception.BizException;
import com.sportbet.common.util.SnowflakeIdGenerator;
import com.sportbet.wallet.domain.dto.LedgerCommand;
import com.sportbet.wallet.domain.enums.LedgerBizType;
import com.sportbet.wallet.domain.vo.LedgerResult;
import com.sportbet.wallet.service.LedgerService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ActivityServiceTest {

    private static final Long USER_ID = 5001L;

    @Mock
    private ActivityConfigMapper activityConfigMapper;
    @Mock
    private ActivityRecordMapper activityRecordMapper;
    @Mock
    private RewardRecordMapper rewardRecordMapper;
    @Mock
    private CheckInRecordMapper checkInRecordMapper;
    @Mock
    private TurnoverStatisticsMapper turnoverStatisticsMapper;
    @Mock
    private ActivityRechargeMapper activityRechargeMapper;
    @Mock
    private LedgerService ledgerService;
    @Mock
    private ActivityIdempotentService idempotentService;
    @Mock
    private ActivityMqProducer activityMqProducer;
    @Mock
    private SnowflakeIdGenerator snowflakeIdGenerator;
    @Mock
    private StringRedisTemplate stringRedisTemplate;
    @Mock
    private ValueOperations<String, String> valueOperations;

    private ActivityServiceImpl activityService;
    private ActivityProperties properties;
    private ActivityConfig firstDepositActivity;
    private ActivityConfig checkInActivity;
    private ActivityConfig cashbackActivity;
    private ActivityConfig turnoverActivity;

    @BeforeEach
    void setUp() {
        properties = new ActivityProperties();
        properties.setRewardSettleImmediate(true);
        ActivityRulesParser rulesParser = new ActivityRulesParser(new ObjectMapper());
        activityService = new ActivityServiceImpl(
                activityConfigMapper, activityRecordMapper, rewardRecordMapper, checkInRecordMapper,
                turnoverStatisticsMapper, activityRechargeMapper, ledgerService, idempotentService,
                activityMqProducer, properties, rulesParser, snowflakeIdGenerator, stringRedisTemplate);

        firstDepositActivity = buildActivity(20001L, "FIRST_DEPOSIT_2026", ActivityType.FIRST_DEPOSIT,
                "{\"minDeposit\":1000,\"bonusAmount\":88,\"turnoverMultiple\":3}");
        checkInActivity = buildActivity(20002L, "DAILY_CHECKIN_2026", ActivityType.DAILY_CHECKIN,
                "{\"rewards\":[{\"day\":1,\"amount\":2},{\"day\":2,\"amount\":3},{\"day\":3,\"amount\":5},{\"day\":7,\"amount\":18}],\"turnoverMultiple\":1}");
        cashbackActivity = buildActivity(20003L, "DEPOSIT_CASHBACK_2026", ActivityType.DEPOSIT_CASHBACK,
                "{\"tiers\":[{\"minDeposit\":1000,\"rate\":0.01},{\"minDeposit\":5000,\"rate\":0.02}],\"turnoverMultiple\":1}");
        turnoverActivity = buildActivity(20004L, "TURNOVER_BONUS_2026", ActivityType.TURNOVER_BONUS,
                "{\"gameTypes\":[\"SPORT_BET\"],\"periodDays\":7,\"tiers\":[{\"minTurnover\":10000,\"reward\":50}],\"turnoverMultiple\":5}");

        when(snowflakeIdGenerator.nextId()).thenReturn(90001L, 90002L, 90003L, 90004L);
        when(ledgerService.recharge(any(LedgerCommand.class))).thenReturn(
                LedgerResult.builder().success(true).ledgerId(7001L).build());
        when(stringRedisTemplate.opsForValue()).thenReturn(valueOperations);
        when(activityConfigMapper.selectActiveActivities()).thenReturn(
                List.of(firstDepositActivity, checkInActivity, cashbackActivity, turnoverActivity));
    }

    @Test
    void signup_success() {
        SignupDTO dto = new SignupDTO();
        dto.setActivityCode("FIRST_DEPOSIT_2026");
        when(activityConfigMapper.selectByCode("FIRST_DEPOSIT_2026")).thenReturn(firstDepositActivity);
        when(activityRecordMapper.selectByActivityAndUser(20001L, USER_ID)).thenReturn(null);
        doAnswer(inv -> 1).when(activityRecordMapper).insert(any(ActivityRecord.class));

        var result = activityService.signup(USER_ID, dto);

        assertEquals("报名成功", result.getMessage());
        verify(activityMqProducer).publishSignup(USER_ID, 20001L, "FIRST_DEPOSIT_2026");
    }

    @Test
    void signup_duplicate() {
        SignupDTO dto = new SignupDTO();
        dto.setActivityCode("FIRST_DEPOSIT_2026");
        when(activityConfigMapper.selectByCode("FIRST_DEPOSIT_2026")).thenReturn(firstDepositActivity);
        when(activityRecordMapper.selectByActivityAndUser(20001L, USER_ID)).thenReturn(new ActivityRecord());

        assertThrows(BizException.class, () -> activityService.signup(USER_ID, dto));
    }

    @Test
    void processPaymentSuccess_firstDepositReward() {
        ActivityRecord record = buildRecord(20001L, USER_ID, ActivityRecordStatus.IN_PROGRESS.getCode());
        when(idempotentService.isPaymentProcessed("PO001")).thenReturn(false);
        when(activityRechargeMapper.countSuccessRecharge(USER_ID)).thenReturn(1);
        when(activityRecordMapper.selectByActivityAndUser(20001L, USER_ID)).thenReturn(record);
        when(rewardRecordMapper.selectList(any())).thenReturn(Collections.emptyList());
        doAnswer(inv -> 1).when(rewardRecordMapper).insert(any(RewardRecord.class));

        activityService.processPaymentSuccess(USER_ID, "PO001", new BigDecimal("1000.0000"));

        verify(rewardRecordMapper).insert(any(RewardRecord.class));
        verify(activityMqProducer).publishReward(anyString(), eq(USER_ID), eq(20001L));
        verify(activityRecordMapper).updateById(any(ActivityRecord.class));
    }

    @Test
    void processPaymentSuccess_repeatFirstDepositSkipped() {
        when(idempotentService.isPaymentProcessed("PO002")).thenReturn(false);
        when(activityRechargeMapper.countSuccessRecharge(USER_ID)).thenReturn(2);
        ActivityRecord record = buildRecord(20001L, USER_ID, ActivityRecordStatus.IN_PROGRESS.getCode());
        when(activityRecordMapper.selectByActivityAndUser(20001L, USER_ID)).thenReturn(record);

        activityService.processPaymentSuccess(USER_ID, "PO002", new BigDecimal("2000.0000"));

        verify(rewardRecordMapper, never()).insert(any());
    }

    @Test
    void checkIn_success() {
        when(checkInRecordMapper.selectByUserAndDate(eq(USER_ID), any(LocalDate.class))).thenReturn(null);
        when(checkInRecordMapper.selectLatestByUser(USER_ID)).thenReturn(null);
        doAnswer(inv -> 1).when(rewardRecordMapper).insert(any(RewardRecord.class));
        doAnswer(inv -> 1).when(checkInRecordMapper).insert(any(CheckInRecord.class));

        var result = activityService.checkIn(USER_ID);

        assertEquals(1, result.getStreakDay());
        assertEquals(new BigDecimal("2"), result.getRewardAmount());
        verify(activityMqProducer).publishReward(anyString(), eq(USER_ID), eq(20002L));
    }

    @Test
    void checkIn_continuousStreak() {
        CheckInRecord latest = new CheckInRecord();
        latest.setCheckInDate(LocalDate.now().minusDays(1));
        latest.setStreakDay(2);
        when(checkInRecordMapper.selectByUserAndDate(eq(USER_ID), any(LocalDate.class))).thenReturn(null);
        when(checkInRecordMapper.selectLatestByUser(USER_ID)).thenReturn(latest);
        doAnswer(inv -> 1).when(rewardRecordMapper).insert(any(RewardRecord.class));
        doAnswer(inv -> 1).when(checkInRecordMapper).insert(any(CheckInRecord.class));

        var result = activityService.checkIn(USER_ID);

        assertEquals(3, result.getStreakDay());
        assertEquals(new BigDecimal("5"), result.getRewardAmount());
    }

    @Test
    void checkIn_breakStreakRestart() {
        CheckInRecord latest = new CheckInRecord();
        latest.setCheckInDate(LocalDate.now().minusDays(3));
        latest.setStreakDay(5);
        when(checkInRecordMapper.selectByUserAndDate(eq(USER_ID), any(LocalDate.class))).thenReturn(null);
        when(checkInRecordMapper.selectLatestByUser(USER_ID)).thenReturn(latest);
        doAnswer(inv -> 1).when(rewardRecordMapper).insert(any(RewardRecord.class));
        doAnswer(inv -> 1).when(checkInRecordMapper).insert(any(CheckInRecord.class));

        var result = activityService.checkIn(USER_ID);

        assertEquals(1, result.getStreakDay());
    }

    @Test
    void checkIn_duplicate() {
        when(checkInRecordMapper.selectByUserAndDate(eq(USER_ID), any(LocalDate.class)))
                .thenReturn(new CheckInRecord());

        assertThrows(BizException.class, () -> activityService.checkIn(USER_ID));
    }

    @Test
    void claimReward_cashbackSuccess() {
        ClaimRewardDTO dto = new ClaimRewardDTO();
        dto.setActivityCode("DEPOSIT_CASHBACK_2026");
        ActivityRecord record = buildRecord(20003L, USER_ID, ActivityRecordStatus.ELIGIBLE.getCode());
        record.setCurrentAmount(new BigDecimal("5000.0000"));
        when(activityConfigMapper.selectByCode("DEPOSIT_CASHBACK_2026")).thenReturn(cashbackActivity);
        when(rewardRecordMapper.selectByUserActivityAndDate(eq(USER_ID), eq(20003L), any(LocalDate.class)))
                .thenReturn(null);
        when(activityRecordMapper.selectByActivityAndUserForUpdate(20003L, USER_ID)).thenReturn(record);
        doAnswer(inv -> 1).when(rewardRecordMapper).insert(any(RewardRecord.class));

        var result = activityService.claimReward(USER_ID, dto);

        assertNotNull(result.getRewardNo());
        assertEquals(new BigDecimal("100.0000"), result.getRewardAmount());
    }

    @Test
    void claimReward_duplicate() {
        ClaimRewardDTO dto = new ClaimRewardDTO();
        dto.setActivityCode("DEPOSIT_CASHBACK_2026");
        when(activityConfigMapper.selectByCode("DEPOSIT_CASHBACK_2026")).thenReturn(cashbackActivity);
        when(rewardRecordMapper.selectByUserActivityAndDate(eq(USER_ID), eq(20003L), any(LocalDate.class)))
                .thenReturn(new RewardRecord());

        assertThrows(BizException.class, () -> activityService.claimReward(USER_ID, dto));
    }

    @Test
    void claimReward_depositInsufficient() {
        ClaimRewardDTO dto = new ClaimRewardDTO();
        dto.setActivityCode("DEPOSIT_CASHBACK_2026");
        ActivityRecord record = buildRecord(20003L, USER_ID, ActivityRecordStatus.IN_PROGRESS.getCode());
        record.setCurrentAmount(new BigDecimal("100.0000"));
        when(activityConfigMapper.selectByCode("DEPOSIT_CASHBACK_2026")).thenReturn(cashbackActivity);
        when(rewardRecordMapper.selectByUserActivityAndDate(eq(USER_ID), eq(20003L), any(LocalDate.class)))
                .thenReturn(null);
        when(activityRecordMapper.selectByActivityAndUserForUpdate(20003L, USER_ID)).thenReturn(record);

        BizException ex = assertThrows(BizException.class, () -> activityService.claimReward(USER_ID, dto));
        assertEquals(ResultCodeEnum.PARAM_ERROR.getCode(), ex.getCode());
    }

    @Test
    void processBetTurnover_andBonus() {
        ActivityRecord record = buildRecord(20004L, USER_ID, ActivityRecordStatus.IN_PROGRESS.getCode());
        when(idempotentService.isTurnoverProcessed("BO001")).thenReturn(false);
        when(turnoverStatisticsMapper.selectByUserSourceDateActivityForUpdate(
                eq(USER_ID), eq("SPORT_BET"), any(LocalDate.class), eq(null))).thenReturn(null);
        when(turnoverStatisticsMapper.selectByUserSourceDateActivityForUpdate(
                eq(USER_ID), eq("SPORT_BET"), any(LocalDate.class), eq(20004L))).thenReturn(null);
        when(rewardRecordMapper.selectLockedRewards(USER_ID)).thenReturn(Collections.emptyList());
        when(activityRecordMapper.selectByActivityAndUser(20004L, USER_ID)).thenReturn(record);
        when(turnoverStatisticsMapper.sumActivityTurnover(eq(USER_ID), eq(20004L), any(LocalDate.class)))
                .thenReturn(new BigDecimal("10000.0000"));
        when(rewardRecordMapper.selectList(any())).thenReturn(Collections.emptyList());
        doAnswer(inv -> 1).when(turnoverStatisticsMapper).insert(any(TurnoverStatistics.class));
        doAnswer(inv -> 1).when(rewardRecordMapper).insert(any(RewardRecord.class));

        activityService.processBetTurnover(USER_ID, TurnoverSource.SPORT_BET,
                new BigDecimal("10000.0000"), "BO001");

        verify(turnoverStatisticsMapper, times(2)).insert(any(TurnoverStatistics.class));
        verify(rewardRecordMapper).insert(any(RewardRecord.class));
        verify(activityMqProducer).publishTurnover(eq(USER_ID), eq("SPORT_BET"), any(), eq("BO001"));
    }

    @Test
    void processBetTurnover_duplicateMqSkipped() {
        when(idempotentService.isTurnoverProcessed("BO002")).thenReturn(true);

        activityService.processBetTurnover(USER_ID, TurnoverSource.SPORT_BET,
                new BigDecimal("100.0000"), "BO002");

        verify(turnoverStatisticsMapper, never()).insert(any());
    }

    @Test
    void settleReward_success() {
        RewardRecord record = buildReward("RW001", 20001L, RewardStatus.PENDING.getCode());
        when(idempotentService.isRewardProcessed("RW001")).thenReturn(false);
        when(rewardRecordMapper.selectByRewardNo("RW001")).thenReturn(record);
        when(activityConfigMapper.selectByIdForUpdate(20001L)).thenReturn(firstDepositActivity);

        activityService.settleReward("RW001");

        ArgumentCaptor<LedgerCommand> captor = ArgumentCaptor.forClass(LedgerCommand.class);
        verify(ledgerService).recharge(captor.capture());
        assertEquals(LedgerBizType.ACTIVITY_REWARD, captor.getValue().getBizType());
        assertEquals(RewardStatus.SETTLED.getCode(), record.getStatus());
    }

    @Test
    void settleReward_duplicate() {
        RewardRecord record = buildReward("RW002", 20001L, RewardStatus.SETTLED.getCode());
        when(idempotentService.isRewardProcessed("RW002")).thenReturn(false);
        when(rewardRecordMapper.selectByRewardNo("RW002")).thenReturn(record);

        activityService.settleReward("RW002");

        verify(ledgerService, never()).recharge(any());
    }

    @Test
    void settleReward_ledgerFailRollback() {
        RewardRecord record = buildReward("RW003", 20001L, RewardStatus.PENDING.getCode());
        when(idempotentService.isRewardProcessed("RW003")).thenReturn(false);
        when(rewardRecordMapper.selectByRewardNo("RW003")).thenReturn(record);
        when(activityConfigMapper.selectByIdForUpdate(20001L)).thenReturn(firstDepositActivity);
        doThrow(new BizException(ResultCodeEnum.SYSTEM_BUSY)).when(ledgerService).recharge(any());

        assertThrows(BizException.class, () -> activityService.settleReward("RW003"));
        assertEquals(RewardStatus.PENDING.getCode(), record.getStatus());
    }

    @Test
    void settleReward_idempotentEarlyReturn() {
        when(idempotentService.isRewardProcessed("RW004")).thenReturn(true);

        activityService.settleReward("RW004");

        verify(rewardRecordMapper, never()).selectByRewardNo(anyString());
    }

    @Test
    void withdrawCheck_blocked() {
        when(activityRechargeMapper.countSuccessRecharge(USER_ID)).thenReturn(0);
        when(rewardRecordMapper.sumRemainTurnover(USER_ID)).thenReturn(new BigDecimal("200.0000"));
        when(rewardRecordMapper.sumLockedBonus(USER_ID)).thenReturn(new BigDecimal("88.0000"));
        when(activityRecordMapper.selectList(any())).thenReturn(List.of(buildRecord(20001L, USER_ID, 0)));

        var result = activityService.withdrawCheck(USER_ID);

        assertFalse(result.getAllowWithdraw());
        assertTrue(result.getReason().contains("未完成首充"));
        assertEquals(new BigDecimal("200.0000"), result.getRemainTurnover());
        assertEquals(new BigDecimal("88.0000"), result.getLockedBonus());
    }

    @Test
    void withdrawCheck_allowed() {
        when(activityRechargeMapper.countSuccessRecharge(USER_ID)).thenReturn(1);
        when(rewardRecordMapper.sumRemainTurnover(USER_ID)).thenReturn(BigDecimal.ZERO);
        when(rewardRecordMapper.sumLockedBonus(USER_ID)).thenReturn(BigDecimal.ZERO);
        when(activityRecordMapper.selectList(any())).thenReturn(Collections.emptyList());

        var result = activityService.withdrawCheck(USER_ID);

        assertTrue(result.getAllowWithdraw());
        assertEquals("允许提款", result.getReason());
    }

    @Test
    void rewardHistory_success() {
        RewardRecord record = buildReward("RW010", 20001L, RewardStatus.SETTLED.getCode());
        Page<RewardRecord> page = new Page<>(1, 20);
        page.setRecords(List.of(record));
        page.setTotal(1);
        when(rewardRecordMapper.selectPage(any(), any())).thenReturn(page);
        when(activityConfigMapper.selectById(20001L)).thenReturn(firstDepositActivity);

        var result = activityService.rewardHistory(USER_ID, new RewardQueryDTO());

        assertEquals(1, result.getTotal());
    }

    @Test
    void signup_activityEnded() {
        ActivityConfig ended = buildActivity(20005L, "ENDED_ACT", ActivityType.FIRST_DEPOSIT,
                "{\"minDeposit\":1000,\"bonusAmount\":88}");
        ended.setStatus(ActivityStatus.ENDED.getCode());
        SignupDTO dto = new SignupDTO();
        dto.setActivityCode("ENDED_ACT");
        when(activityConfigMapper.selectByCode("ENDED_ACT")).thenReturn(ended);

        assertThrows(BizException.class, () -> activityService.signup(USER_ID, dto));
    }

    @Test
    void createReward_duplicatePayout() {
        when(checkInRecordMapper.selectByUserAndDate(eq(USER_ID), any(LocalDate.class))).thenReturn(null);
        when(checkInRecordMapper.selectLatestByUser(USER_ID)).thenReturn(null);
        doThrow(new DuplicateKeyException("dup")).when(rewardRecordMapper).insert(any(RewardRecord.class));

        assertThrows(BizException.class, () -> activityService.checkIn(USER_ID));
    }

    @Test
    void listActivities_success() {
        when(activityRecordMapper.selectByActivityAndUser(anyLong(), eq(USER_ID))).thenReturn(null);

        var result = activityService.listActivities(USER_ID);

        assertEquals(4, result.size());
        assertFalse(result.get(0).getJoined());
    }

    @Test
    void checkInHistory_success() {
        CheckInRecord record = new CheckInRecord();
        record.setCheckInDate(LocalDate.now());
        record.setStreakDay(2);
        record.setRewardAmount(new BigDecimal("3.0000"));
        when(checkInRecordMapper.selectRecentByUser(USER_ID, 30)).thenReturn(List.of(record));

        var result = activityService.checkInHistory(USER_ID);

        assertEquals(1, result.size());
        assertEquals(2, result.get(0).getStreakDay());
    }

    @Test
    void getTurnover_success() {
        TurnoverStatistics stat = new TurnoverStatistics();
        stat.setSourceType("SPORT_BET");
        stat.setDailyAmount(new BigDecimal("500.0000"));
        stat.setTotalAmount(new BigDecimal("1500.0000"));
        when(turnoverStatisticsMapper.sumDailyByUser(USER_ID, LocalDate.now())).thenReturn(new BigDecimal("500.0000"));
        when(turnoverStatisticsMapper.sumTotalByUser(USER_ID)).thenReturn(new BigDecimal("1500.0000"));
        when(turnoverStatisticsMapper.selectByUserAndDate(USER_ID, LocalDate.now())).thenReturn(List.of(stat));

        var result = activityService.getTurnover(USER_ID, null);

        assertEquals(new BigDecimal("500.0000"), result.getTodayTurnover());
        assertEquals(1, result.getItems().size());
    }

    @Test
    void processPaymentSuccess_idempotentSkipped() {
        when(idempotentService.isPaymentProcessed("PO003")).thenReturn(true);

        activityService.processPaymentSuccess(USER_ID, "PO003", new BigDecimal("1000.0000"));

        verify(activityRechargeMapper, never()).countSuccessRecharge(anyLong());
    }

    @Test
    void processPaymentSuccess_updatesCashbackProgress() {
        ActivityRecord cashbackRecord = buildRecord(20003L, USER_ID, ActivityRecordStatus.IN_PROGRESS.getCode());
        when(idempotentService.isPaymentProcessed("PO004")).thenReturn(false);
        when(activityRechargeMapper.countSuccessRecharge(USER_ID)).thenReturn(2);
        when(activityRecordMapper.selectByActivityAndUser(20001L, USER_ID)).thenReturn(null);
        when(activityRecordMapper.selectByActivityAndUserForUpdate(20003L, USER_ID)).thenReturn(cashbackRecord);
        when(activityRechargeMapper.sumSuccessAmountByUserAndDate(eq(USER_ID), any(), any()))
                .thenReturn(new BigDecimal("5000.0000"));

        activityService.processPaymentSuccess(USER_ID, "PO004", new BigDecimal("500.0000"));

        verify(activityRecordMapper).updateById(cashbackRecord);
        assertEquals(new BigDecimal("5000.0000"), cashbackRecord.getCurrentAmount());
    }

    @Test
    void signup_duplicateKeyOnInsert() {
        SignupDTO dto = new SignupDTO();
        dto.setActivityCode("FIRST_DEPOSIT_2026");
        when(activityConfigMapper.selectByCode("FIRST_DEPOSIT_2026")).thenReturn(firstDepositActivity);
        when(activityRecordMapper.selectByActivityAndUser(20001L, USER_ID)).thenReturn(null);
        doThrow(new DuplicateKeyException("dup")).when(activityRecordMapper).insert(any(ActivityRecord.class));

        assertThrows(BizException.class, () -> activityService.signup(USER_ID, dto));
    }

    @Test
    void signup_activityNotStarted() {
        ActivityConfig future = buildActivity(20006L, "FUTURE_ACT", ActivityType.FIRST_DEPOSIT,
                "{\"minDeposit\":1000,\"bonusAmount\":88}");
        future.setStartTime(LocalDateTime.now().plusDays(10));
        SignupDTO dto = new SignupDTO();
        dto.setActivityCode("FUTURE_ACT");
        when(activityConfigMapper.selectByCode("FUTURE_ACT")).thenReturn(future);

        BizException ex = assertThrows(BizException.class, () -> activityService.signup(USER_ID, dto));
        assertEquals(ResultCodeEnum.ORDER_STATUS_ERROR.getCode(), ex.getCode());
    }

    @Test
    void compensateReward_delegatesToSettle() {
        RewardRecord record = buildReward("RW020", 20001L, RewardStatus.PENDING.getCode());
        when(idempotentService.isRewardProcessed("RW020")).thenReturn(false);
        when(rewardRecordMapper.selectByRewardNo("RW020")).thenReturn(record);
        when(activityConfigMapper.selectByIdForUpdate(20001L)).thenReturn(firstDepositActivity);

        activityService.compensateReward("RW020");

        verify(ledgerService).recharge(any(LedgerCommand.class));
    }

    @Test
    void claimReward_notSignedUp() {
        ClaimRewardDTO dto = new ClaimRewardDTO();
        dto.setActivityCode("DEPOSIT_CASHBACK_2026");
        when(activityConfigMapper.selectByCode("DEPOSIT_CASHBACK_2026")).thenReturn(cashbackActivity);
        when(rewardRecordMapper.selectByUserActivityAndDate(eq(USER_ID), eq(20003L), any(LocalDate.class)))
                .thenReturn(null);
        when(activityRecordMapper.selectByActivityAndUserForUpdate(20003L, USER_ID)).thenReturn(null);

        assertThrows(BizException.class, () -> activityService.claimReward(USER_ID, dto));
    }

    private ActivityConfig buildActivity(Long id, String code, ActivityType type, String rulesJson) {
        ActivityConfig config = new ActivityConfig();
        config.setId(id);
        config.setActivityCode(code);
        config.setActivityName(code);
        config.setActivityType(type.getCode());
        config.setRulesJson(rulesJson);
        config.setStartTime(LocalDateTime.now().minusDays(1));
        config.setEndTime(LocalDateTime.now().plusDays(365));
        config.setBudget(new BigDecimal("1000000.0000"));
        config.setUsedBudget(BigDecimal.ZERO);
        config.setStatus(ActivityStatus.ACTIVE.getCode());
        return config;
    }

    private ActivityRecord buildRecord(Long activityId, Long userId, int status) {
        ActivityRecord record = new ActivityRecord();
        record.setId(80001L);
        record.setRecordNo("AR80001");
        record.setActivityId(activityId);
        record.setUserId(userId);
        record.setCurrentAmount(BigDecimal.ZERO);
        record.setStatus(status);
        return record;
    }

    private RewardRecord buildReward(String rewardNo, Long activityId, int status) {
        RewardRecord record = new RewardRecord();
        record.setRewardNo(rewardNo);
        record.setUserId(USER_ID);
        record.setActivityId(activityId);
        record.setRewardType(ActivityType.FIRST_DEPOSIT.getCode());
        record.setRewardAmount(new BigDecimal("88.0000"));
        record.setTurnoverRequirement(new BigDecimal("264.0000"));
        record.setTurnoverCompleted(BigDecimal.ZERO);
        record.setStatus(status);
        return record;
    }
}
