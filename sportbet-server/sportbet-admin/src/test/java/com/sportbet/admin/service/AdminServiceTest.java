package com.sportbet.admin.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sportbet.activity.domain.entity.ActivityConfig;
import com.sportbet.activity.domain.entity.RewardRecord;
import com.sportbet.activity.mapper.ActivityConfigMapper;
import com.sportbet.activity.mapper.ActivityRecordMapper;
import com.sportbet.activity.mapper.CheckInRecordMapper;
import com.sportbet.activity.mapper.RewardRecordMapper;
import com.sportbet.activity.service.ActivityService;
import com.sportbet.admin.mapper.OperationLogMapper;
import com.sportbet.admin.mapper.SystemConfigMapper;
import com.sportbet.agent.properties.AgentProperties;
import com.sportbet.admin.domain.dto.AdminLedgerQueryDTO;
import com.sportbet.admin.domain.dto.AdminOrderQueryDTO;
import com.sportbet.admin.domain.dto.AdminResettleDTO;
import com.sportbet.admin.domain.dto.AdminRewardReissueDTO;
import com.sportbet.admin.domain.dto.AdminRiskQueryDTO;
import com.sportbet.admin.domain.dto.AdminUserActionDTO;
import com.sportbet.admin.domain.dto.AdminUserQueryDTO;
import com.sportbet.admin.domain.dto.AdminWalletQueryDTO;
import com.sportbet.admin.domain.dto.AdminFreezeQueryDTO;
import com.sportbet.admin.domain.dto.AdminWalletAdjustDTO;
import com.sportbet.admin.domain.vo.AdminDashboardVO;
import com.sportbet.admin.security.AdminRole;
import com.sportbet.admin.security.AdminSecurityExpressions;
import com.sportbet.admin.service.impl.AdminServiceImpl;
import com.sportbet.agent.mapper.AgentInfoMapper;
import com.sportbet.agent.mapper.AgentRelationMapper;
import com.sportbet.agent.mapper.AgentReportMapper;
import com.sportbet.agent.mapper.CommissionRecordMapper;
import com.sportbet.casino.domain.entity.CasinoBetOrder;
import com.sportbet.casino.domain.entity.CasinoSettlement;
import com.sportbet.casino.mapper.CasinoBetOrderMapper;
import com.sportbet.casino.mapper.CasinoSettlementMapper;
import com.sportbet.casino.service.CasinoService;
import com.sportbet.common.enums.ResultCodeEnum;
import com.sportbet.common.exception.BizException;
import com.sportbet.common.result.PageResult;
import com.sportbet.crypto.domain.entity.CryptoRecharge;
import com.sportbet.crypto.mapper.CryptoRechargeMapper;
import com.sportbet.crypto.mapper.CryptoWithdrawMapper;
import com.sportbet.crypto.properties.CryptoProperties;
import com.sportbet.crypto.service.CryptoService;
import com.sportbet.lottery.domain.entity.LotteryIssue;
import com.sportbet.lottery.domain.entity.LotteryOrder;
import com.sportbet.lottery.mapper.LotteryChaseMapper;
import com.sportbet.lottery.mapper.LotteryIssueMapper;
import com.sportbet.lottery.mapper.LotteryOrderMapper;
import com.sportbet.lottery.service.LotteryService;
import com.sportbet.payment.domain.entity.PaymentChannel;
import com.sportbet.payment.domain.entity.RechargeOrder;
import com.sportbet.payment.domain.enums.RechargeOrderStatus;
import com.sportbet.payment.mapper.PaymentCallbackLogMapper;
import com.sportbet.payment.mapper.PaymentChannelMapper;
import com.sportbet.payment.mapper.RechargeOrderMapper;
import com.sportbet.payment.mapper.WithdrawOrderMapper;
import com.sportbet.payment.service.PaymentService;
import com.sportbet.slot.domain.entity.SlotSpinRecord;
import com.sportbet.slot.mapper.SlotSpinRecordMapper;
import com.sportbet.slot.service.SlotService;
import com.sportbet.sportsbook.domain.entity.BetDetail;
import com.sportbet.sportsbook.domain.entity.BetOrder;
import com.sportbet.sportsbook.mapper.BetDetailMapper;
import com.sportbet.sportsbook.mapper.BetOrderMapper;
import com.sportbet.sportsbook.mapper.MatchInfoMapper;
import com.sportbet.sportsbook.mapper.OddsInfoMapper;
import com.sportbet.sportsbook.properties.SportsbookProperties;
import com.sportbet.sportsbook.simulator.MatchScheduler;
import com.sportbet.sportsbook.service.SportsbookService;
import com.sportbet.sportsbook.websocket.OddsPushService;
import org.springframework.beans.factory.ObjectProvider;
import com.sportbet.user.domain.entity.LoginLog;
import com.sportbet.user.domain.entity.User;
import com.sportbet.user.domain.enums.UserStatus;
import com.sportbet.user.mapper.LoginLogMapper;
import com.sportbet.user.mapper.UserProfileMapper;
import com.sportbet.user.mapper.UserMapper;
import com.sportbet.wallet.domain.entity.WalletAccount;
import com.sportbet.wallet.domain.vo.LedgerVO;
import com.sportbet.common.util.SnowflakeIdGenerator;
import com.sportbet.wallet.domain.entity.WalletFreezeRecord;
import com.sportbet.wallet.domain.entity.WalletLedger;
import com.sportbet.wallet.mapper.WalletFreezeRecordMapper;
import com.sportbet.wallet.mapper.WalletLedgerMapper;
import com.sportbet.wallet.service.LedgerService;
import com.sportbet.wallet.mapper.WalletAccountMapper;
import com.sportbet.wallet.service.WalletLedgerQueryService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class AdminServiceTest {

    private static final Long USER_ID = 10001L;

    @Mock private UserMapper userMapper;
    @Mock private UserProfileMapper userProfileMapper;
    @Mock private LoginLogMapper loginLogMapper;
    @Mock private WalletAccountMapper walletAccountMapper;
    @Mock private WalletLedgerMapper walletLedgerMapper;
    @Mock private WalletFreezeRecordMapper walletFreezeRecordMapper;
    @Mock private WalletLedgerQueryService walletLedgerQueryService;
    @Mock private LedgerService ledgerService;
    @Mock private SnowflakeIdGenerator snowflakeIdGenerator;
    @Mock private RechargeOrderMapper rechargeOrderMapper;
    @Mock private WithdrawOrderMapper withdrawOrderMapper;
    @Mock private PaymentChannelMapper paymentChannelMapper;
    @Mock private PaymentCallbackLogMapper paymentCallbackLogMapper;
    @Mock private PaymentService paymentService;
    @Mock private CryptoRechargeMapper cryptoRechargeMapper;
    @Mock private CryptoWithdrawMapper cryptoWithdrawMapper;
    @Mock private CryptoService cryptoService;
    @Mock private CryptoProperties cryptoProperties;
    @Mock private BetOrderMapper betOrderMapper;
    @Mock private BetDetailMapper betDetailMapper;
    @Mock private MatchInfoMapper matchInfoMapper;
    @Mock private OddsInfoMapper oddsInfoMapper;
    @Mock private SportsbookService sportsbookService;
    @Mock private OddsPushService oddsPushService;
    @Mock private ObjectProvider<MatchScheduler> matchSchedulerProvider;
    @Mock private SportsbookProperties sportsbookProperties;
    @Mock private CasinoBetOrderMapper casinoBetOrderMapper;
    @Mock private CasinoSettlementMapper casinoSettlementMapper;
    @Mock private CasinoService casinoService;
    @Mock private SlotSpinRecordMapper slotSpinRecordMapper;
    @Mock private SlotService slotService;
    @Mock private LotteryOrderMapper lotteryOrderMapper;
    @Mock private LotteryChaseMapper lotteryChaseMapper;
    @Mock private LotteryIssueMapper lotteryIssueMapper;
    @Mock private LotteryService lotteryService;
    @Mock private AgentInfoMapper agentInfoMapper;
    @Mock private AgentRelationMapper agentRelationMapper;
    @Mock private AgentReportMapper agentReportMapper;
    @Mock private CommissionRecordMapper commissionRecordMapper;
    @Mock private ActivityConfigMapper activityConfigMapper;
    @Mock private ActivityRecordMapper activityRecordMapper;
    @Mock private CheckInRecordMapper checkInRecordMapper;
    @Mock private RewardRecordMapper rewardRecordMapper;
    @Mock private ActivityService activityService;
    @Mock private SystemConfigMapper systemConfigMapper;
    @Mock private OperationLogMapper operationLogMapper;
    @Mock private AgentProperties agentProperties;

    private AdminServiceImpl adminService;

    @BeforeEach
    void setUp() {
        adminService = new AdminServiceImpl(
                userMapper, userProfileMapper, loginLogMapper, walletAccountMapper, walletLedgerMapper,
                walletFreezeRecordMapper, walletLedgerQueryService, ledgerService, snowflakeIdGenerator,
                rechargeOrderMapper, withdrawOrderMapper, paymentChannelMapper, paymentCallbackLogMapper, paymentService,
                cryptoRechargeMapper, cryptoWithdrawMapper, cryptoService, cryptoProperties,
                betOrderMapper, betDetailMapper, matchInfoMapper, oddsInfoMapper, sportsbookService,
                oddsPushService, matchSchedulerProvider, sportsbookProperties,
                casinoBetOrderMapper, casinoSettlementMapper, casinoService,
                slotSpinRecordMapper, slotService, lotteryOrderMapper, lotteryChaseMapper,
                lotteryIssueMapper, lotteryService, agentInfoMapper, agentRelationMapper, agentReportMapper,
                commissionRecordMapper, activityConfigMapper, activityRecordMapper, checkInRecordMapper,
                rewardRecordMapper, activityService, systemConfigMapper, operationLogMapper, agentProperties);
        when(cryptoProperties.getApiKey()).thenReturn("crypto-test-key");
        when(agentProperties.getDefaultL1Rate()).thenReturn(new BigDecimal("0.0500"));
        when(agentProperties.getDefaultL2Rate()).thenReturn(new BigDecimal("0.0200"));
        when(agentProperties.isCommissionSettleImmediate()).thenReturn(true);
    }

    @Test
    void listUsers_success() {
        User user = buildUser();
        Page<User> page = new Page<>(1, 20);
        page.setRecords(List.of(user));
        page.setTotal(1);
        when(userMapper.selectPage(any(), any())).thenReturn(page);

        var result = adminService.listUsers(new AdminUserQueryDTO());

        assertEquals(1, result.getTotal());
        assertEquals(USER_ID, result.getRecords().get(0).getUserId());
    }

    @Test
    void getUserDetail_notFound() {
        when(userMapper.selectById(USER_ID)).thenReturn(null);
        assertThrows(BizException.class, () -> adminService.getUserDetail(USER_ID));
    }

    @Test
    void freezeUser_success() {
        User user = buildUser();
        when(userMapper.selectById(USER_ID)).thenReturn(user);

        var result = adminService.freezeUser(action(USER_ID));

        assertTrue(result.getSuccess());
        assertEquals(UserStatus.FROZEN.getCode(), user.getStatus());
        verify(userMapper).updateById(user);
    }

    @Test
    void listLedgers_success() {
        LedgerVO ledger = LedgerVO.builder().ledgerNo("L001").build();
        when(walletLedgerQueryService.queryLedgers(any())).thenReturn(PageResult.of(1L, List.of(ledger)));

        var result = adminService.listLedgers(new AdminLedgerQueryDTO());

        assertEquals(1, result.getTotal());
    }

    @Test
    void getWalletDetail_success() {
        WalletAccount fiat = new WalletAccount();
        fiat.setUserId(USER_ID);
        fiat.setAccountType("FIAT");
        fiat.setAvailableBalance(new BigDecimal("1000"));
        fiat.setFrozenBalance(new BigDecimal("50"));
        WalletAccount usdt = new WalletAccount();
        usdt.setUserId(USER_ID);
        usdt.setAccountType("USDT");
        usdt.setAvailableBalance(new BigDecimal("200"));
        usdt.setFrozenBalance(BigDecimal.ZERO);
        when(walletAccountMapper.selectList(any())).thenReturn(List.of(fiat, usdt));

        var result = adminService.getWalletDetail(USER_ID);

        assertEquals(new BigDecimal("1000"), result.getFiatBalance());
        assertEquals(new BigDecimal("200"), result.getUsdtBalance());
    }

    @Test
    void resendPaymentCallback_success() {
        RechargeOrder order = new RechargeOrder();
        order.setOrderNo("PO001");
        order.setChannelId(1L);
        order.setAmount(new BigDecimal("100"));
        PaymentChannel channel = new PaymentChannel();
        channel.setMerchantId("M001");
        channel.setApiKey("pay-key");
        when(rechargeOrderMapper.selectByOrderNo("PO001")).thenReturn(order);
        when(paymentChannelMapper.selectById(1L)).thenReturn(channel);

        var result = adminService.resendPaymentCallback("PO001");

        assertTrue(result.getSuccess());
        verify(paymentService).handleCallback(any(), eq("127.0.0.1"));
    }

    @Test
    void getPaymentDetail_success() {
        RechargeOrder order = new RechargeOrder();
        order.setOrderNo("PO002");
        order.setUserId(USER_ID);
        order.setAmount(new BigDecimal("200"));
        order.setStatus(RechargeOrderStatus.SUCCESS.getCode());
        when(rechargeOrderMapper.selectByOrderNo("PO002")).thenReturn(order);
        when(paymentCallbackLogMapper.selectList(any())).thenReturn(Collections.emptyList());

        var result = adminService.getPaymentDetail("PO002");

        assertEquals("PO002", result.getOrderNo());
        assertNotNull(result.getStatusDesc());
    }

    @Test
    void resettleSportsbook_success() {
        BetDetail detail = new BetDetail();
        detail.setMatchId(9001L);
        when(betDetailMapper.selectByOrderNo("BO001")).thenReturn(List.of(detail));

        var result = adminService.resettleSportsbook(resettle("BO001"));

        assertTrue(result.getSuccess());
        verify(sportsbookService).settleByMatch(9001L);
    }

    @Test
    void resettleCasino_success() {
        CasinoBetOrder order = new CasinoBetOrder();
        order.setOrderNo("CO001");
        order.setTableId(1L);
        order.setRoundNo("R001");
        CasinoSettlement settlement = new CasinoSettlement();
        settlement.setGameResult("BANKER");
        when(casinoBetOrderMapper.selectByOrderNo("CO001")).thenReturn(order);
        when(casinoSettlementMapper.selectByOrderNo("CO001")).thenReturn(settlement);

        var result = adminService.resettleCasino(resettle("CO001"));

        assertTrue(result.getSuccess());
        verify(casinoService).settleByRound(eq(1L), eq("R001"), eq("BANKER"), anyString());
    }

    @Test
    void resettleSlot_success() {
        SlotSpinRecord record = new SlotSpinRecord();
        record.setSpinNo("SP001");
        record.setSessionId(10L);
        record.setWinAmount(new BigDecimal("50"));
        when(slotSpinRecordMapper.selectBySpinNo("SP001")).thenReturn(record);

        var result = adminService.resettleSlot(resettle("SP001"));

        assertTrue(result.getSuccess());
        verify(slotService).settleSpin(any());
    }

    @Test
    void reissueActivityReward_success() {
        AdminRewardReissueDTO dto = new AdminRewardReissueDTO();
        dto.setRewardNo("RW001");

        var result = adminService.reissueActivityReward(dto);

        assertTrue(result.getSuccess());
        verify(activityService).compensateReward("RW001");
    }

    @Test
    void riskFreeze_success() {
        User user = buildUser();
        when(userMapper.selectById(USER_ID)).thenReturn(user);

        var result = adminService.riskFreeze(action(USER_ID));

        assertTrue(result.getSuccess());
        assertEquals(UserStatus.FROZEN.getCode(), user.getStatus());
    }

    @Test
    void listRiskUsers_withDuplicateIp() {
        User user = buildUser();
        Page<User> page = new Page<>(1, 20);
        page.setRecords(List.of(user));
        page.setTotal(1);
        when(userMapper.selectPage(any(), any())).thenReturn(page);
        LoginLog log = new LoginLog();
        log.setLoginIp("1.2.3.4");
        log.setDeviceType("MOBILE");
        when(loginLogMapper.selectOne(any())).thenReturn(log);
        when(loginLogMapper.selectCount(any())).thenReturn(5L);
        when(betOrderMapper.selectCount(any())).thenReturn(0L);
        when(cryptoWithdrawMapper.selectCount(any())).thenReturn(0L);

        var result = adminService.listRiskUsers(new AdminRiskQueryDTO());

        assertEquals(1, result.getRecords().size());
        assertTrue(result.getRecords().get(0).getRiskTags().contains("重复IP"));
    }

    @Test
    void listActivities_success() {
        ActivityConfig config = new ActivityConfig();
        config.setId(1L);
        config.setActivityCode("ACT001");
        when(activityConfigMapper.selectList(any())).thenReturn(List.of(config));

        var result = adminService.listActivities();

        assertEquals(1, result.size());
        assertEquals("ACT001", result.get(0).get("activityCode"));
    }

    @Test
    void listActivityRewards_success() {
        RewardRecord record = new RewardRecord();
        record.setRewardNo("RW010");
        record.setActivityId(1L);
        record.setRewardAmount(new BigDecimal("10"));
        record.setStatus(1);
        Page<RewardRecord> page = new Page<>(1, 20);
        page.setRecords(List.of(record));
        page.setTotal(1);
        when(rewardRecordMapper.selectPage(any(), any())).thenReturn(page);
        ActivityConfig config = new ActivityConfig();
        config.setActivityCode("ACT001");
        when(activityConfigMapper.selectById(1L)).thenReturn(config);

        var result = adminService.listActivityRewards(new AdminOrderQueryDTO());

        assertEquals(1, result.getTotal());
    }

    @Test
    void listWallets_success() {
        WalletAccount account = new WalletAccount();
        account.setUserId(USER_ID);
        account.setAccountType("FIAT");
        account.setAvailableBalance(new BigDecimal("500"));
        account.setFrozenBalance(BigDecimal.ZERO);
        Page<WalletAccount> page = new Page<>(1, 20);
        page.setRecords(List.of(account));
        page.setTotal(1);
        when(walletAccountMapper.selectPage(any(), any())).thenReturn(page);

        var result = adminService.listWallets(new AdminWalletQueryDTO());

        assertEquals(1, result.getTotal());
    }

    @Test
    void resettleLottery_success() {
        LotteryOrder order = new LotteryOrder();
        order.setOrderNo("LO001");
        order.setPeriod("2026001");
        LotteryIssue issue = new LotteryIssue();
        issue.setDrawNumbers("1,2,3,4,5,6,7");
        when(lotteryOrderMapper.selectByOrderNo("LO001")).thenReturn(order);
        when(lotteryIssueMapper.selectOne(any())).thenReturn(issue);

        var result = adminService.resettleLottery(resettle("LO001"));

        assertTrue(result.getSuccess());
        verify(lotteryService).settleByIssue(eq("2026001"), eq("1,2,3,4,5,6,7"), anyString());
    }

    @Test
    void resendCryptoCallback_notFound() {
        when(cryptoRechargeMapper.selectOne(any())).thenReturn(null);
        assertThrows(BizException.class, () -> adminService.resendCryptoCallback("CR001"));
    }

    @Test
    void getDashboard_success() {
        when(userMapper.selectCount(any())).thenReturn(3L, 100L, 2L);
        when(rechargeOrderMapper.selectMaps(any())).thenReturn(List.of(Map.of("total", BigDecimal.TEN)));
        when(rechargeOrderMapper.selectCount(any())).thenReturn(1L);
        when(cryptoRechargeMapper.selectMaps(any())).thenReturn(List.of(Map.of("total", BigDecimal.ONE)));
        when(cryptoRechargeMapper.selectCount(any())).thenReturn(1L);
        when(cryptoWithdrawMapper.selectMaps(any())).thenReturn(List.of(Map.of("total", BigDecimal.valueOf(5))));
        when(cryptoWithdrawMapper.selectCount(any())).thenReturn(2L, 1L);
        when(betOrderMapper.selectMaps(any())).thenReturn(List.of(Map.of("total", BigDecimal.valueOf(20))));
        when(betOrderMapper.selectCount(any())).thenReturn(4L);
        when(casinoBetOrderMapper.selectMaps(any())).thenReturn(List.of(Map.of("total", BigDecimal.ZERO)));
        when(casinoBetOrderMapper.selectCount(any())).thenReturn(0L);
        when(slotSpinRecordMapper.selectMaps(any())).thenReturn(List.of(Map.of("total", BigDecimal.ZERO)));
        when(slotSpinRecordMapper.selectCount(any())).thenReturn(0L);
        when(lotteryOrderMapper.selectMaps(any())).thenReturn(List.of(Map.of("total", BigDecimal.ZERO)));
        when(lotteryOrderMapper.selectCount(any())).thenReturn(0L);
        when(rechargeOrderMapper.selectList(any())).thenReturn(Collections.emptyList());
        when(cryptoWithdrawMapper.selectList(any())).thenReturn(Collections.emptyList());

        AdminDashboardVO dashboard = adminService.getDashboard();

        assertNotNull(dashboard.getStatDate());
        assertEquals(3L, dashboard.getTodayNewUsers());
        assertEquals(100L, dashboard.getTotalUsers());
        assertEquals(2L, dashboard.getFrozenUserCount());
        assertEquals(0, BigDecimal.TEN.compareTo(dashboard.getTodayFiatRechargeAmount()));
        assertEquals(4L, dashboard.getTodayTotalBetCount());
    }

    @Test
    void security_canReadRoles() {
        assertTrue(AdminSecurityExpressions.canRead(AdminRole.ADMIN.getCode()));
        assertTrue(AdminSecurityExpressions.canRead(AdminRole.OPERATOR.getCode()));
        assertTrue(AdminSecurityExpressions.canRead(AdminRole.AUDITOR.getCode()));
        assertFalse(AdminSecurityExpressions.canRead("USER"));
    }

    @Test
    void security_canWriteRoles() {
        assertTrue(AdminSecurityExpressions.canWrite(AdminRole.ADMIN.getCode()));
        assertTrue(AdminSecurityExpressions.canWrite(AdminRole.OPERATOR.getCode()));
        assertFalse(AdminSecurityExpressions.canWrite(AdminRole.AUDITOR.getCode()));
    }

    @Test
    void security_requireWriteForbidden() {
        BizException ex = assertThrows(BizException.class,
                () -> AdminSecurityExpressions.requireWrite(AdminRole.AUDITOR.getCode()));
        assertEquals(ResultCodeEnum.FORBIDDEN.getCode(), ex.getCode());
    }

    @Test
    void security_adminRoleCheck() {
        assertTrue(AdminRole.isAdminRole("ADMIN"));
        assertTrue(AdminRole.isAdminRole("AUDITOR"));
        assertFalse(AdminRole.isAdminRole("USER"));
    }

    private User buildUser() {
        User user = new User();
        user.setId(USER_ID);
        user.setUsername("testuser");
        user.setPhone("13800000000");
        user.setInviteCode("INV001");
        user.setStatus(UserStatus.NORMAL.getCode());
        user.setCreatedAt(LocalDateTime.now());
        return user;
    }

    private AdminUserActionDTO action(Long userId) {
        AdminUserActionDTO dto = new AdminUserActionDTO();
        dto.setUserId(userId);
        dto.setReason("test");
        return dto;
    }

    private AdminResettleDTO resettle(String orderNo) {
        AdminResettleDTO dto = new AdminResettleDTO();
        dto.setOrderNo(orderNo);
        return dto;
    }
}
