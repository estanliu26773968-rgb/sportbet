package com.sportbet.vip.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sportbet.common.enums.ResultCodeEnum;
import com.sportbet.common.exception.BizException;
import com.sportbet.common.util.SnowflakeIdGenerator;
import com.sportbet.user.domain.entity.User;
import com.sportbet.user.mapper.UserMapper;
import com.sportbet.user.mapper.UserProfileMapper;
import com.sportbet.vip.domain.entity.VipGrowthRecordEntity;
import com.sportbet.vip.domain.entity.VipLevelEntity;
import com.sportbet.vip.domain.entity.VipPrivilegeEntity;
import com.sportbet.vip.domain.entity.VipRewardRecordEntity;
import com.sportbet.vip.domain.entity.VipUserEntity;
import com.sportbet.vip.domain.enums.VipGrowthSource;
import com.sportbet.vip.domain.enums.VipRewardStatus;
import com.sportbet.vip.domain.enums.VipRewardType;
import com.sportbet.vip.domain.vo.VipInfoVO;
import com.sportbet.vip.mapper.VipGrowthConfigMapper;
import com.sportbet.vip.mapper.VipGrowthRecordMapper;
import com.sportbet.vip.mapper.VipLevelMapper;
import com.sportbet.vip.mapper.VipPrivilegeMapper;
import com.sportbet.vip.mapper.VipRewardRecordMapper;
import com.sportbet.vip.mapper.VipRiskRecordMapper;
import com.sportbet.vip.mapper.VipUserMapper;
import com.sportbet.vip.service.impl.VipServiceImpl;
import com.sportbet.vip.support.VipIssueSupport;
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
import org.springframework.jdbc.core.JdbcTemplate;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class VipServiceTest {

    private static final Long USER_ID = 90001L;

    @Mock private VipLevelMapper levelMapper;
    @Mock private VipPrivilegeMapper privilegeMapper;
    @Mock private VipGrowthConfigMapper growthConfigMapper;
    @Mock private VipUserMapper vipUserMapper;
    @Mock private VipGrowthRecordMapper growthRecordMapper;
    @Mock private VipRewardRecordMapper rewardRecordMapper;
    @Mock private VipRiskRecordMapper riskRecordMapper;
    @Mock private UserMapper userMapper;
    @Mock private UserProfileMapper userProfileMapper;
    @Mock private JdbcTemplate jdbcTemplate;
    @Mock private SnowflakeIdGenerator snowflakeIdGenerator;
    @Mock private LedgerService ledgerService;
    @Mock private VipIssueSupport vipIssueSupport;

    private VipServiceImpl vipService;
    private long idSeq = 1000L;

    @BeforeEach
    void setUp() {
        vipService = new VipServiceImpl(levelMapper, privilegeMapper, growthConfigMapper, vipUserMapper,
                growthRecordMapper, rewardRecordMapper, riskRecordMapper, userMapper, userProfileMapper,
                jdbcTemplate, snowflakeIdGenerator, ledgerService, vipIssueSupport);
        when(snowflakeIdGenerator.nextId()).thenAnswer(inv -> ++idSeq);
        when(levelMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(enabledLevels());
        when(privilegeMapper.selectOne(any(LambdaQueryWrapper.class))).thenAnswer(inv -> privilegeForLevel(140102L));
        when(userMapper.selectById(USER_ID)).thenReturn(user());
        doAnswer(inv -> {
            VipUserEntity entity = inv.getArgument(0);
            return 1;
        }).when(vipUserMapper).insert(any(VipUserEntity.class));
        doAnswer(inv -> {
            VipUserEntity entity = inv.getArgument(0);
            return 1;
        }).when(vipUserMapper).updateById(any(VipUserEntity.class));
        doAnswer(inv -> 1).when(growthRecordMapper).insert(any(VipGrowthRecordEntity.class));
        when(rewardRecordMapper.selectCount(any(LambdaQueryWrapper.class))).thenReturn(0L);
        doAnswer(inv -> 1).when(rewardRecordMapper).insert(any(VipRewardRecordEntity.class));
        mockJdbcZero();
    }

    @Test
    void vip001_newUserDefaultsToVip0() {
        when(vipUserMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(null);
        when(rewardRecordMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of());

        VipInfoVO info = vipService.getInfo(USER_ID);
        ArgumentCaptor<VipUserEntity> captor = ArgumentCaptor.forClass(VipUserEntity.class);
        verify(vipUserMapper).insert(captor.capture());
        assertEquals("VIP0", captor.getValue().getLevelCode());
        assertEquals(0, captor.getValue().getLevelRank());
        assertNotNull(info);
        assertEquals("VIP0", info.getLevelCode());
    }

    @Test
    void vip002_validBetIncreasesGrowth() {
        when(vipUserMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(buildVipUser("VIP0", 0, 0L));

        vipService.applyValidBetGrowth(USER_ID, new BigDecimal("150.50"),
                VipGrowthSource.SPORT_SETTLED.getCode(), "BO001", LocalDate.now());

        ArgumentCaptor<VipUserEntity> userCaptor = ArgumentCaptor.forClass(VipUserEntity.class);
        verify(vipUserMapper).updateById(userCaptor.capture());
        assertEquals(150L, userCaptor.getValue().getTotalGrowth());
    }

    @Test
    void vip003_autoUpgradeWhenThresholdReached() {
        when(vipUserMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(buildVipUser("VIP0", 0, 90L));

        vipService.applyValidBetGrowth(USER_ID, new BigDecimal("20"),
                VipGrowthSource.SPORT_SETTLED.getCode(), "BO002", LocalDate.now());

        ArgumentCaptor<VipUserEntity> userCaptor = ArgumentCaptor.forClass(VipUserEntity.class);
        verify(vipUserMapper).updateById(userCaptor.capture());
        assertEquals("VIP1", userCaptor.getValue().getLevelCode());
        assertEquals(1, userCaptor.getValue().getLevelRank());
    }

    @Test
    void vip004_upgradeRewardCreated() {
        when(vipUserMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(buildVipUser("VIP0", 0, 95L));

        vipService.applyValidBetGrowth(USER_ID, new BigDecimal("10"),
                VipGrowthSource.LOTTERY_VALID.getCode(), "LO001", LocalDate.now());

        verify(rewardRecordMapper, atLeastOnce()).insert(any(VipRewardRecordEntity.class));
    }

    @Test
    void vip005_retentionFailureDowngrades() {
        VipUserEntity vipUser = buildVipUser("VIP2", 2, 600L);
        when(vipUserMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(vipUser));
        when(jdbcTemplate.queryForObject(anyString(), eq(BigDecimal.class), any(Object[].class)))
                .thenReturn(BigDecimal.ZERO);

        int downgraded = vipService.runRetentionDowngrade();

        assertEquals(1, downgraded);
        ArgumentCaptor<VipUserEntity> userCaptor = ArgumentCaptor.forClass(VipUserEntity.class);
        verify(vipUserMapper).updateById(userCaptor.capture());
        assertEquals("VIP1", userCaptor.getValue().getLevelCode());
    }

    @Test
    void vip006_rebateAmountCorrect() {
        VipUserEntity vipUser = buildVipUser("VIP1", 1, 200L);
        when(vipUserMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(vipUser));
        when(rewardRecordMapper.selectCount(any(LambdaQueryWrapper.class))).thenReturn(0L);
        when(rewardRecordMapper.selectOne(any(LambdaQueryWrapper.class))).thenAnswer(inv -> {
            VipRewardRecordEntity record = new VipRewardRecordEntity();
            record.setId(2001L);
            record.setUserId(USER_ID);
            record.setUsername("player");
            record.setRewardType(VipRewardType.REBATE.getCode());
            record.setRewardAmount(new BigDecimal("10.0000"));
            record.setStatus(VipRewardStatus.PENDING_CLAIM.getCode());
            return record;
        });
        when(jdbcTemplate.queryForObject(anyString(), eq(BigDecimal.class), any(Object[].class)))
                .thenReturn(new BigDecimal("10000"), BigDecimal.ZERO, BigDecimal.ZERO);
        when(ledgerService.recharge(any())).thenReturn(LedgerResult.builder().success(true).ledgerId(8001L).build());

        int issued = vipService.runDailyRebate(LocalDate.now().minusDays(1));

        assertEquals(1, issued);
        ArgumentCaptor<VipRewardRecordEntity> rewardCaptor = ArgumentCaptor.forClass(VipRewardRecordEntity.class);
        verify(rewardRecordMapper, atLeastOnce()).insert(rewardCaptor.capture());
        assertEquals(new BigDecimal("10.0000"), rewardCaptor.getValue().getRewardAmount());
    }

    @Test
    void vip007_apiInfoMatchesUserState() {
        when(vipUserMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(buildVipUser("VIP1", 1, 150L));
        when(rewardRecordMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of());
        when(jdbcTemplate.queryForObject(anyString(), eq(BigDecimal.class), any(Object[].class)))
                .thenReturn(new BigDecimal("40"));

        VipInfoVO info = vipService.getInfo(USER_ID);

        assertEquals("VIP1", info.getLevelCode());
        assertEquals(150L, info.getCurrentGrowth());
        assertEquals(new BigDecimal("120"), info.getTodayBet());
        assertTrue(info.getProgressPercent() >= 0);
    }

    @Test
    void vip008_growthRecordMatchesDbState() {
        when(vipUserMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(buildVipUser("VIP0", 0, 0L));
        when(growthRecordMapper.selectPage(any(Page.class), any(LambdaQueryWrapper.class)))
                .thenAnswer(inv -> {
                    VipGrowthRecordEntity record = new VipGrowthRecordEntity();
                    record.setUserId(USER_ID);
                    record.setGrowthValue(50L);
                    record.setAfterGrowth(50L);
                    record.setBeforeLevel("VIP0");
                    record.setAfterLevel("VIP0");
                    record.setSourceType(VipGrowthSource.SPORT_SETTLED.getCode());
                    record.setSourceAmount(new BigDecimal("50"));
                    record.setStatDate(LocalDate.now());
                    Page<VipGrowthRecordEntity> page = new Page<>(1, 10);
                    page.setRecords(List.of(record));
                    page.setTotal(1);
                    return page;
                });

        vipService.applyValidBetGrowth(USER_ID, new BigDecimal("50"),
                VipGrowthSource.SPORT_SETTLED.getCode(), "BO003", LocalDate.now());
        var page = vipService.listUserGrowthRecords(USER_ID, new com.sportbet.vip.domain.dto.VipPageQueryDTO());

        assertEquals(1, page.getTotal());
        assertEquals(50L, page.getRecords().get(0).getGrowthValue());
        assertEquals("VIP0", page.getRecords().get(0).getAfterLevel());
    }

    private void mockJdbcZero() {
        when(jdbcTemplate.queryForObject(anyString(), eq(BigDecimal.class), any(Object[].class)))
                .thenReturn(BigDecimal.ZERO);
    }

    private User user() {
        User user = new User();
        user.setId(USER_ID);
        user.setUsername("player");
        return user;
    }

    private VipUserEntity buildVipUser(String levelCode, int rank, long growth) {
        VipUserEntity entity = new VipUserEntity();
        entity.setId(1L);
        entity.setUserId(USER_ID);
        entity.setUsername("player");
        entity.setLevelCode(levelCode);
        entity.setLevelRank(rank);
        entity.setTotalGrowth(growth);
        entity.setClaimBlocked(0);
        return entity;
    }

    private List<VipLevelEntity> enabledLevels() {
        return List.of(
                level("VIP0", 0, 0L, 140101L),
                level("VIP1", 1, 100L, 140102L),
                level("VIP2", 2, 500L, 140103L)
        );
    }

    private VipLevelEntity level(String code, int rank, long growth, long id) {
        VipLevelEntity level = new VipLevelEntity();
        level.setId(id);
        level.setLevelCode(code);
        level.setLevelName(code);
        level.setLevelRank(rank);
        level.setRequiredGrowth(growth);
        level.setUpgradeBonus(new BigDecimal("18"));
        level.setWeeklyBonus(new BigDecimal("8"));
        level.setMonthlyBonus(new BigDecimal("28"));
        level.setBirthdayBonus(new BigDecimal("88"));
        level.setRescueBonus(BigDecimal.ZERO);
        level.setStatus("ENABLED");
        level.setSortOrder(rank);
        return level;
    }

    private VipPrivilegeEntity privilegeForLevel(Long levelId) {
        VipPrivilegeEntity p = new VipPrivilegeEntity();
        p.setLevelId(levelId);
        p.setLevelCode("VIP1");
        p.setRebateBonusRate(new BigDecimal("0.0010"));
        p.setDedicatedCs(0);
        p.setWithdrawCountDaily(3);
        p.setWithdrawAmountLimit(new BigDecimal("80000"));
        p.setActivityEligible(1);
        p.setPrivilegeDesc("测试权益");
        return p;
    }
}
