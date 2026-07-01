package com.sportbet.admin.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sportbet.activity.domain.entity.ActivityConfig;
import com.sportbet.activity.domain.entity.ActivityRecord;
import com.sportbet.activity.domain.entity.CheckInRecord;
import com.sportbet.activity.domain.entity.RewardRecord;
import com.sportbet.activity.domain.enums.ActivityRecordStatus;
import com.sportbet.activity.domain.enums.ActivityStatus;
import com.sportbet.activity.domain.enums.ActivityType;
import com.sportbet.activity.domain.enums.RewardStatus;
import com.sportbet.activity.domain.vo.RewardVO;
import com.sportbet.activity.mapper.ActivityConfigMapper;
import com.sportbet.activity.mapper.ActivityRecordMapper;
import com.sportbet.activity.mapper.CheckInRecordMapper;
import com.sportbet.activity.mapper.RewardRecordMapper;
import com.sportbet.activity.service.ActivityService;
import com.sportbet.admin.domain.dto.AdminActivityQueryDTO;
import com.sportbet.admin.domain.dto.AdminActivityUpdateDTO;
import com.sportbet.admin.domain.dto.AdminAuditLogQueryDTO;
import com.sportbet.admin.domain.dto.AdminFreezeQueryDTO;
import com.sportbet.admin.domain.dto.AdminLedgerQueryDTO;
import com.sportbet.admin.domain.dto.AdminFundOverviewQueryDTO;
import com.sportbet.admin.domain.dto.AdminFundReconcileQueryDTO;
import com.sportbet.admin.domain.dto.AdminMatchQueryDTO;
import com.sportbet.admin.domain.dto.AdminMatchStatusUpdateDTO;
import com.sportbet.admin.domain.dto.AdminOddsQueryDTO;
import com.sportbet.admin.domain.dto.AdminOddsUpdateDTO;
import com.sportbet.admin.domain.dto.AdminOrderQueryDTO;
import com.sportbet.admin.domain.dto.AdminResettleDTO;
import com.sportbet.admin.domain.dto.AdminRewardReissueDTO;
import com.sportbet.admin.domain.dto.AdminRiskQueryDTO;
import com.sportbet.admin.domain.dto.AdminUserActionDTO;
import com.sportbet.admin.domain.dto.AdminUserQueryDTO;
import com.sportbet.admin.domain.dto.AdminWalletAdjustDTO;
import com.sportbet.admin.domain.dto.AdminWithdrawAuditDTO;
import com.sportbet.admin.domain.dto.AdminWalletQueryDTO;
import com.sportbet.admin.domain.dto.AdminPaymentChannelSaveDTO;
import com.sportbet.admin.domain.dto.AdminSystemConfigSaveDTO;
import com.sportbet.admin.domain.entity.OperationLog;
import com.sportbet.admin.domain.entity.SystemConfig;
import com.sportbet.admin.mapper.OperationLogMapper;
import com.sportbet.admin.mapper.SystemConfigMapper;
import com.sportbet.admin.domain.vo.AdminActivityDetailVO;
import com.sportbet.admin.domain.vo.AdminActivityRecordVO;
import com.sportbet.admin.domain.vo.AdminCheckInRecordVO;
import com.sportbet.admin.domain.vo.AdminActionResultVO;
import com.sportbet.admin.domain.vo.AdminAgentReportVO;
import com.sportbet.admin.domain.vo.AdminAgentTeamNodeVO;
import com.sportbet.admin.domain.vo.AdminAgentVO;
import com.sportbet.admin.domain.vo.AdminAgentWithdrawVO;
import com.sportbet.admin.domain.vo.AdminCallbackLogVO;
import com.sportbet.admin.domain.vo.AdminDashboardVO;
import com.sportbet.admin.domain.vo.AdminFundChainTraceVO;
import com.sportbet.admin.domain.vo.AdminFundOverviewVO;
import com.sportbet.admin.domain.vo.AdminAuditRecordVO;
import com.sportbet.admin.domain.vo.AdminLoginLogVO;
import com.sportbet.admin.domain.vo.AdminMarketSummaryVO;
import com.sportbet.admin.domain.vo.AdminOperationLogVO;
import com.sportbet.admin.domain.vo.AdminOddsPushStatusVO;
import com.sportbet.admin.domain.vo.AdminOddsVO;
import com.sportbet.admin.domain.vo.AdminOrderSummaryVO;
import com.sportbet.admin.domain.vo.AdminPaymentChannelStatsVO;
import com.sportbet.admin.domain.vo.AdminPaymentChannelVO;
import com.sportbet.admin.domain.vo.AdminSystemConfigVO;
import com.sportbet.admin.domain.vo.AdminPaymentDetailVO;
import com.sportbet.admin.domain.vo.AdminRechargeReportVO;
import com.sportbet.admin.domain.vo.AdminRiskUserVO;
import com.sportbet.admin.domain.vo.AdminUserVO;
import com.sportbet.admin.domain.vo.AdminWalletAuditVO;
import com.sportbet.admin.domain.vo.AdminWalletDetailVO;
import com.sportbet.admin.domain.vo.AdminWalletFreezeVO;
import com.sportbet.admin.domain.vo.AdminWalletVO;
import com.sportbet.admin.domain.vo.AdminWithdrawDetailVO;
import com.sportbet.admin.domain.vo.AdminWithdrawVO;
import com.sportbet.admin.service.AdminService;
import com.sportbet.admin.security.AdminRole;
import com.sportbet.agent.properties.AgentProperties;
import com.sportbet.agent.domain.entity.AgentInfo;
import com.sportbet.agent.domain.entity.AgentRelation;
import com.sportbet.agent.domain.entity.AgentReport;
import com.sportbet.agent.domain.entity.CommissionRecord;
import com.sportbet.agent.domain.enums.AgentLevel;
import com.sportbet.agent.domain.enums.CommissionStatus;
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
import com.sportbet.common.util.SnowflakeIdGenerator;
import com.sportbet.common.exception.BizException;
import com.sportbet.common.result.PageResult;
import com.sportbet.crypto.domain.dto.CryptoRechargeCallbackDTO;
import com.sportbet.crypto.domain.enums.CryptoRechargeStatus;
import com.sportbet.crypto.domain.enums.CryptoWithdrawStatus;
import com.sportbet.crypto.domain.entity.CryptoRecharge;
import com.sportbet.crypto.domain.vo.CryptoRechargeDailyReportRow;
import com.sportbet.crypto.domain.entity.CryptoWithdraw;
import com.sportbet.crypto.mapper.CryptoRechargeMapper;
import com.sportbet.crypto.mapper.CryptoWithdrawMapper;
import com.sportbet.crypto.properties.CryptoProperties;
import com.sportbet.crypto.service.CryptoService;
import com.sportbet.crypto.util.CryptoSignUtil;
import com.sportbet.lottery.domain.entity.LotteryChase;
import com.sportbet.lottery.domain.entity.LotteryIssue;
import com.sportbet.lottery.domain.entity.LotteryOrder;
import com.sportbet.lottery.mapper.LotteryChaseMapper;
import com.sportbet.lottery.mapper.LotteryIssueMapper;
import com.sportbet.lottery.mapper.LotteryOrderMapper;
import com.sportbet.lottery.service.LotteryService;
import com.sportbet.payment.domain.dto.PaymentCallbackDTO;
import com.sportbet.payment.domain.entity.PaymentCallbackLog;
import com.sportbet.payment.domain.entity.PaymentChannel;
import com.sportbet.payment.domain.entity.RechargeOrder;
import com.sportbet.payment.domain.entity.WithdrawOrder;
import com.sportbet.payment.domain.enums.WithdrawOrderStatus;
import com.sportbet.payment.domain.enums.PaymentChannelStatus;
import com.sportbet.payment.domain.enums.PaymentChannelType;
import com.sportbet.payment.domain.enums.RechargeOrderStatus;
import com.sportbet.payment.domain.vo.PaymentChannelStatsRow;
import com.sportbet.payment.domain.vo.RechargeDailyReportRow;
import com.sportbet.payment.mapper.PaymentCallbackLogMapper;
import com.sportbet.payment.mapper.PaymentChannelMapper;
import com.sportbet.payment.mapper.RechargeOrderMapper;
import com.sportbet.payment.mapper.WithdrawOrderMapper;
import com.sportbet.payment.service.PaymentService;
import com.sportbet.payment.util.PaymentSignUtil;
import com.sportbet.slot.domain.dto.ResultCallbackDTO;
import com.sportbet.slot.domain.entity.SlotSpinRecord;
import com.sportbet.slot.mapper.SlotSpinRecordMapper;
import com.sportbet.slot.service.SlotService;
import com.sportbet.sportsbook.domain.dto.MatchQueryDTO;
import com.sportbet.sportsbook.domain.entity.BetDetail;
import com.sportbet.sportsbook.domain.entity.BetOrder;
import com.sportbet.sportsbook.domain.entity.MatchInfo;
import com.sportbet.sportsbook.domain.entity.OddsInfo;
import com.sportbet.sportsbook.domain.enums.MarketType;
import com.sportbet.sportsbook.domain.enums.MatchBetStatus;
import com.sportbet.sportsbook.domain.enums.MatchStatus;
import com.sportbet.sportsbook.domain.enums.OddsStatus;
import com.sportbet.sportsbook.domain.enums.SelectionType;
import com.sportbet.sportsbook.domain.vo.MatchVO;
import com.sportbet.sportsbook.mapper.OddsInfoMapper;
import com.sportbet.sportsbook.properties.SportsbookProperties;
import com.sportbet.sportsbook.simulator.MatchScheduler;
import com.sportbet.sportsbook.websocket.OddsPushService;
import com.sportbet.sportsbook.websocket.model.MatchUpdatePayload;
import com.sportbet.sportsbook.websocket.model.OddsUpdatePayload;
import com.sportbet.sportsbook.mapper.BetDetailMapper;
import com.sportbet.sportsbook.mapper.BetOrderMapper;
import com.sportbet.sportsbook.mapper.MatchInfoMapper;
import com.sportbet.sportsbook.service.SportsbookService;
import com.sportbet.user.domain.entity.LoginLog;
import com.sportbet.user.domain.entity.User;
import com.sportbet.user.domain.entity.UserProfile;
import com.sportbet.user.domain.enums.LoginStatus;
import com.sportbet.user.domain.enums.UserStatus;
import com.sportbet.user.mapper.LoginLogMapper;
import com.sportbet.user.mapper.UserMapper;
import com.sportbet.user.mapper.UserProfileMapper;
import com.sportbet.wallet.domain.dto.LedgerCommand;
import com.sportbet.wallet.domain.dto.LedgerQueryDTO;
import com.sportbet.wallet.domain.entity.WalletAccount;
import com.sportbet.wallet.domain.entity.WalletFreezeRecord;
import com.sportbet.wallet.domain.entity.WalletLedger;
import com.sportbet.wallet.domain.enums.AccountType;
import com.sportbet.wallet.domain.enums.FreezeStatus;
import com.sportbet.wallet.domain.enums.LedgerBizType;
import com.sportbet.wallet.domain.enums.SettleType;
import com.sportbet.wallet.domain.vo.LedgerResult;
import com.sportbet.wallet.domain.vo.LedgerVO;
import com.sportbet.wallet.mapper.WalletAccountMapper;
import com.sportbet.wallet.mapper.WalletFreezeRecordMapper;
import com.sportbet.wallet.mapper.WalletLedgerMapper;
import com.sportbet.wallet.service.LedgerService;
import com.sportbet.wallet.service.WalletLedgerQueryService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Service
public class AdminServiceImpl implements AdminService {

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();
    private static final String CONFIG_USDT_CHAIN = "USDT_CHAIN";
    private static final String CONFIG_ODDS = "ODDS";
    private static final String CONFIG_LIMIT = "LIMIT";
    private static final String CONFIG_REBATE = "REBATE";
    private static final String CONFIG_AGENT_COMMISSION = "AGENT_COMMISSION";
    private static final Set<String> AUDIT_ACTIONS = Set.of(
            "AUDIT_APPROVE", "AUDIT_REJECT", "ADJUST", "FREEZE", "UNFREEZE", "REISSUE", "RECHARGE_CONFIRM"
    );
    private static final int EXPORT_MAX_ROWS = 5000;
    private static final Map<String, List<String>> FUND_BIZ_CATEGORIES = Map.of(
            "RECHARGE", List.of("RECHARGE", "USDT_RECHARGE"),
            "WITHDRAW", List.of("WITHDRAW", "USDT_WITHDRAW"),
            "SPORT", List.of("SPORT_BET", "SPORT_SETTLE"),
            "LOTTERY", List.of("LOTTERY_BET", "LOTTERY_REWARD"),
            "CASINO", List.of("CASINO_BET", "CASINO_SETTLE"),
            "SLOT", List.of("SLOT_SPIN", "SLOT_REWARD"),
            "PAYOUT", List.of("SPORT_SETTLE", "CASINO_SETTLE", "SLOT_REWARD", "LOTTERY_REWARD"),
            "ACTIVITY", List.of("ACTIVITY_REWARD"),
            "AGENT", List.of("AGENT_COMMISSION")
    );

    private final UserMapper userMapper;
    private final UserProfileMapper userProfileMapper;
    private final LoginLogMapper loginLogMapper;
    private final WalletAccountMapper walletAccountMapper;
    private final WalletLedgerMapper walletLedgerMapper;
    private final WalletFreezeRecordMapper walletFreezeRecordMapper;
    private final WalletLedgerQueryService walletLedgerQueryService;
    private final LedgerService ledgerService;
    private final SnowflakeIdGenerator snowflakeIdGenerator;
    private final RechargeOrderMapper rechargeOrderMapper;
    private final WithdrawOrderMapper withdrawOrderMapper;
    private final PaymentChannelMapper paymentChannelMapper;
    private final PaymentCallbackLogMapper paymentCallbackLogMapper;
    private final PaymentService paymentService;
    private final CryptoRechargeMapper cryptoRechargeMapper;
    private final CryptoWithdrawMapper cryptoWithdrawMapper;
    private final CryptoService cryptoService;
    private final CryptoProperties cryptoProperties;
    private final BetOrderMapper betOrderMapper;
    private final BetDetailMapper betDetailMapper;
    private final MatchInfoMapper matchInfoMapper;
    private final OddsInfoMapper oddsInfoMapper;
    private final SportsbookService sportsbookService;
    private final OddsPushService oddsPushService;
    private final ObjectProvider<MatchScheduler> matchSchedulerProvider;
    private final SportsbookProperties sportsbookProperties;
    private final CasinoBetOrderMapper casinoBetOrderMapper;
    private final CasinoSettlementMapper casinoSettlementMapper;
    private final CasinoService casinoService;
    private final SlotSpinRecordMapper slotSpinRecordMapper;
    private final SlotService slotService;
    private final LotteryOrderMapper lotteryOrderMapper;
    private final LotteryChaseMapper lotteryChaseMapper;
    private final LotteryIssueMapper lotteryIssueMapper;
    private final LotteryService lotteryService;
    private final AgentInfoMapper agentInfoMapper;
    private final AgentRelationMapper agentRelationMapper;
    private final AgentReportMapper agentReportMapper;
    private final CommissionRecordMapper commissionRecordMapper;
    private final ActivityConfigMapper activityConfigMapper;
    private final ActivityRecordMapper activityRecordMapper;
    private final CheckInRecordMapper checkInRecordMapper;
    private final RewardRecordMapper rewardRecordMapper;
    private final ActivityService activityService;
    private final SystemConfigMapper systemConfigMapper;
    private final OperationLogMapper operationLogMapper;
    private final AgentProperties agentProperties;

    public AdminServiceImpl(UserMapper userMapper,
                            UserProfileMapper userProfileMapper,
                            LoginLogMapper loginLogMapper,
                            WalletAccountMapper walletAccountMapper,
                            WalletLedgerMapper walletLedgerMapper,
                            WalletFreezeRecordMapper walletFreezeRecordMapper,
                            WalletLedgerQueryService walletLedgerQueryService,
                            LedgerService ledgerService,
                            SnowflakeIdGenerator snowflakeIdGenerator,
                            RechargeOrderMapper rechargeOrderMapper,
                            WithdrawOrderMapper withdrawOrderMapper,
                            PaymentChannelMapper paymentChannelMapper,
                            PaymentCallbackLogMapper paymentCallbackLogMapper,
                            PaymentService paymentService,
                            CryptoRechargeMapper cryptoRechargeMapper,
                            CryptoWithdrawMapper cryptoWithdrawMapper,
                            CryptoService cryptoService,
                            CryptoProperties cryptoProperties,
                            BetOrderMapper betOrderMapper,
                            BetDetailMapper betDetailMapper,
                            MatchInfoMapper matchInfoMapper,
                            OddsInfoMapper oddsInfoMapper,
                            SportsbookService sportsbookService,
                            OddsPushService oddsPushService,
                            ObjectProvider<MatchScheduler> matchSchedulerProvider,
                            SportsbookProperties sportsbookProperties,
                            CasinoBetOrderMapper casinoBetOrderMapper,
                            CasinoSettlementMapper casinoSettlementMapper,
                            CasinoService casinoService,
                            SlotSpinRecordMapper slotSpinRecordMapper,
                            SlotService slotService,
                            LotteryOrderMapper lotteryOrderMapper,
                            LotteryChaseMapper lotteryChaseMapper,
                            LotteryIssueMapper lotteryIssueMapper,
                            LotteryService lotteryService,
                            AgentInfoMapper agentInfoMapper,
                            AgentRelationMapper agentRelationMapper,
                            AgentReportMapper agentReportMapper,
                            CommissionRecordMapper commissionRecordMapper,
                            ActivityConfigMapper activityConfigMapper,
                            ActivityRecordMapper activityRecordMapper,
                            CheckInRecordMapper checkInRecordMapper,
                            RewardRecordMapper rewardRecordMapper,
                            ActivityService activityService,
                            SystemConfigMapper systemConfigMapper,
                            OperationLogMapper operationLogMapper,
                            AgentProperties agentProperties) {
        this.userMapper = userMapper;
        this.userProfileMapper = userProfileMapper;
        this.loginLogMapper = loginLogMapper;
        this.walletAccountMapper = walletAccountMapper;
        this.walletLedgerMapper = walletLedgerMapper;
        this.walletFreezeRecordMapper = walletFreezeRecordMapper;
        this.walletLedgerQueryService = walletLedgerQueryService;
        this.ledgerService = ledgerService;
        this.snowflakeIdGenerator = snowflakeIdGenerator;
        this.rechargeOrderMapper = rechargeOrderMapper;
        this.withdrawOrderMapper = withdrawOrderMapper;
        this.paymentChannelMapper = paymentChannelMapper;
        this.paymentCallbackLogMapper = paymentCallbackLogMapper;
        this.paymentService = paymentService;
        this.cryptoRechargeMapper = cryptoRechargeMapper;
        this.cryptoWithdrawMapper = cryptoWithdrawMapper;
        this.cryptoService = cryptoService;
        this.cryptoProperties = cryptoProperties;
        this.betOrderMapper = betOrderMapper;
        this.betDetailMapper = betDetailMapper;
        this.matchInfoMapper = matchInfoMapper;
        this.oddsInfoMapper = oddsInfoMapper;
        this.sportsbookService = sportsbookService;
        this.oddsPushService = oddsPushService;
        this.matchSchedulerProvider = matchSchedulerProvider;
        this.sportsbookProperties = sportsbookProperties;
        this.casinoBetOrderMapper = casinoBetOrderMapper;
        this.casinoSettlementMapper = casinoSettlementMapper;
        this.casinoService = casinoService;
        this.slotSpinRecordMapper = slotSpinRecordMapper;
        this.slotService = slotService;
        this.lotteryOrderMapper = lotteryOrderMapper;
        this.lotteryChaseMapper = lotteryChaseMapper;
        this.lotteryIssueMapper = lotteryIssueMapper;
        this.lotteryService = lotteryService;
        this.agentInfoMapper = agentInfoMapper;
        this.agentRelationMapper = agentRelationMapper;
        this.agentReportMapper = agentReportMapper;
        this.commissionRecordMapper = commissionRecordMapper;
        this.activityConfigMapper = activityConfigMapper;
        this.activityRecordMapper = activityRecordMapper;
        this.checkInRecordMapper = checkInRecordMapper;
        this.rewardRecordMapper = rewardRecordMapper;
        this.activityService = activityService;
        this.systemConfigMapper = systemConfigMapper;
        this.operationLogMapper = operationLogMapper;
        this.agentProperties = agentProperties;
    }

    @Override
    public PageResult<AdminUserVO> listUsers(AdminUserQueryDTO query) {
        LambdaQueryWrapper<User> wrapper = buildUserWrapper(query);
        Page<User> page = userMapper.selectPage(new Page<>(query.getPageNum(), query.getPageSize()), wrapper);
        List<AdminUserVO> records = page.getRecords().stream().map(this::toUserVO).collect(Collectors.toList());
        return PageResult.of(page.getTotal(), records);
    }

    @Override
    public AdminUserVO getUserDetail(Long userId) {
        User user = requireUser(userId);
        return toUserVO(user);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AdminActionResultVO freezeUser(AdminUserActionDTO request) {
        User user = requireUser(request.getUserId());
        user.setStatus(UserStatus.FROZEN.getCode());
        user.setUpdatedAt(LocalDateTime.now());
        userMapper.updateById(user);
        return AdminActionResultVO.builder().success(true).message("用户已冻结").build();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AdminActionResultVO unfreezeUser(AdminUserActionDTO request) {
        User user = requireUser(request.getUserId());
        user.setStatus(UserStatus.NORMAL.getCode());
        user.setUpdatedAt(LocalDateTime.now());
        userMapper.updateById(user);
        return AdminActionResultVO.builder().success(true).message("用户已解冻").build();
    }

    @Override
    public PageResult<AdminWalletVO> listWallets(AdminWalletQueryDTO query) {
        LambdaQueryWrapper<WalletAccount> wrapper = new LambdaQueryWrapper<>();
        if (query.getUserId() != null) {
            wrapper.eq(WalletAccount::getUserId, query.getUserId());
        }
        if (StringUtils.hasText(query.getAccountType())) {
            wrapper.eq(WalletAccount::getAccountType, query.getAccountType());
        }
        Page<WalletAccount> page = walletAccountMapper.selectPage(
                new Page<>(query.getPageNum(), query.getPageSize()), wrapper);
        List<AdminWalletVO> records = page.getRecords().stream().map(this::toWalletVO).collect(Collectors.toList());
        return PageResult.of(page.getTotal(), records);
    }

    @Override
    public PageResult<LedgerVO> listLedgers(AdminLedgerQueryDTO query) {
        LedgerQueryDTO ledgerQuery = new LedgerQueryDTO();
        ledgerQuery.setUserId(query.getUserId());
        if (StringUtils.hasText(query.getBizType())) {
            ledgerQuery.setBizType(LedgerBizType.valueOf(query.getBizType()));
        }
        ledgerQuery.setBizOrderNo(query.getBizOrderNo());
        ledgerQuery.setStartTime(query.getStartTime());
        ledgerQuery.setEndTime(query.getEndTime());
        ledgerQuery.setPage(query.getPageNum());
        ledgerQuery.setSize(query.getPageSize());
        return walletLedgerQueryService.queryLedgers(ledgerQuery);
    }

    @Override
    public AdminWalletDetailVO getWalletDetail(Long userId) {
        List<WalletAccount> accounts = walletAccountMapper.selectList(new LambdaQueryWrapper<WalletAccount>()
                .eq(WalletAccount::getUserId, userId));
        BigDecimal fiatBalance = BigDecimal.ZERO;
        BigDecimal fiatFrozen = BigDecimal.ZERO;
        BigDecimal usdtBalance = BigDecimal.ZERO;
        BigDecimal usdtFrozen = BigDecimal.ZERO;
        for (WalletAccount account : accounts) {
            if (AccountType.FIAT.name().equalsIgnoreCase(account.getAccountType())) {
                fiatBalance = fiatBalance.add(account.getAvailableBalance());
                fiatFrozen = fiatFrozen.add(account.getFrozenBalance());
            } else if (AccountType.USDT.name().equalsIgnoreCase(account.getAccountType())) {
                usdtBalance = usdtBalance.add(account.getAvailableBalance());
                usdtFrozen = usdtFrozen.add(account.getFrozenBalance());
            }
        }
        return AdminWalletDetailVO.builder()
                .userId(userId)
                .fiatBalance(fiatBalance)
                .fiatFrozen(fiatFrozen)
                .usdtBalance(usdtBalance)
                .usdtFrozen(usdtFrozen)
                .accounts(accounts.stream().map(this::toWalletVO).collect(Collectors.toList()))
                .build();
    }

    @Override
    public PageResult<RechargeOrder> listRechargeOrders(AdminOrderQueryDTO query) {
        LambdaQueryWrapper<RechargeOrder> wrapper = buildOrderWrapper(query);
        Page<RechargeOrder> page = rechargeOrderMapper.selectPage(
                new Page<>(query.getPageNum(), query.getPageSize()), wrapper);
        return PageResult.of(page.getTotal(), page.getRecords());
    }

    @Override
    public AdminPaymentDetailVO getPaymentDetail(String orderNo) {
        RechargeOrder order = rechargeOrderMapper.selectByOrderNo(orderNo);
        if (order == null) {
            throw new BizException(ResultCodeEnum.ORDER_NOT_FOUND);
        }
        List<PaymentCallbackLog> logs = paymentCallbackLogMapper.selectList(new LambdaQueryWrapper<PaymentCallbackLog>()
                .eq(PaymentCallbackLog::getOrderNo, orderNo)
                .orderByDesc(PaymentCallbackLog::getCreatedAt));
        RechargeOrderStatus status = RechargeOrderStatus.fromCode(order.getStatus());
        return AdminPaymentDetailVO.builder()
                .orderNo(order.getOrderNo())
                .userId(order.getUserId())
                .amount(order.getAmount())
                .actualAmount(order.getActualAmount())
                .status(order.getStatus())
                .statusDesc(status.getDesc())
                .paidAt(order.getPaidAt())
                .callbackLogs(logs.stream().map(this::toCallbackLogVO).collect(Collectors.toList()))
                .build();
    }

    @Override
    public AdminActionResultVO resendPaymentCallback(String orderNo) {
        RechargeOrder order = rechargeOrderMapper.selectByOrderNo(orderNo);
        if (order == null) {
            throw new BizException(ResultCodeEnum.ORDER_NOT_FOUND);
        }
        PaymentChannel channel = paymentChannelMapper.selectById(order.getChannelId());
        if (channel == null) {
            throw new BizException(ResultCodeEnum.PAYMENT_CHANNEL_ERROR);
        }
        String timestamp = String.valueOf(System.currentTimeMillis());
        String thirdOrderNo = order.getChannelOrderNo() != null ? order.getChannelOrderNo()
                : "RESEND-" + timestamp;
        PaymentCallbackDTO callback = new PaymentCallbackDTO();
        callback.setMerchantNo(channel.getMerchantId());
        callback.setOrderNo(order.getOrderNo());
        callback.setThirdOrderNo(thirdOrderNo);
        callback.setAmount(order.getAmount());
        callback.setStatus("SUCCESS");
        callback.setTimestamp(timestamp);
        String content = PaymentSignUtil.buildSignContent(callback.getMerchantNo(), callback.getOrderNo(),
                callback.getThirdOrderNo(), callback.getAmount(), callback.getStatus(), callback.getTimestamp());
        callback.setSign(PaymentSignUtil.sign(channel.getApiKey(), content));
        paymentService.handleCallback(callback, "127.0.0.1");
        return AdminActionResultVO.builder().success(true).message("支付回调已重发").build();
    }

    @Override
    public List<AdminPaymentChannelStatsVO> listPaymentChannelStats(AdminOrderQueryDTO query) {
        LocalDateTime endAt = resolveStatsEndExclusive(query.getEndTime());
        List<PaymentChannel> channels = paymentChannelMapper.selectList(
                new LambdaQueryWrapper<PaymentChannel>().orderByAsc(PaymentChannel::getId));
        Map<Long, PaymentChannelStatsRow> statsMap = rechargeOrderMapper
                .selectChannelStats(query.getStartTime(), endAt)
                .stream()
                .collect(Collectors.toMap(PaymentChannelStatsRow::getChannelId, row -> row, (a, b) -> a));

        return channels.stream()
                .map(channel -> buildChannelStatsVO(channel, statsMap.get(channel.getId())))
                .collect(Collectors.toList());
    }

    @Override
    public PageResult<AdminRechargeReportVO> listRechargeReport(AdminOrderQueryDTO query) {
        LocalDateTime startAt = resolveReportStart(query.getStartTime());
        LocalDateTime endAt = resolveReportEndExclusive(query.getEndTime());
        if (!startAt.isBefore(endAt)) {
            throw new BizException(ResultCodeEnum.PARAM_ERROR, "开始时间必须早于结束时间");
        }

        Map<LocalDate, RechargeDailyReportRow> fiatMap = rechargeOrderMapper.selectDailyReport(startAt, endAt)
                .stream()
                .collect(Collectors.toMap(RechargeDailyReportRow::getReportDate, row -> row, (a, b) -> a, LinkedHashMap::new));
        Map<LocalDate, CryptoRechargeDailyReportRow> usdtMap = cryptoRechargeMapper.selectDailyReport(startAt, endAt)
                .stream()
                .collect(Collectors.toMap(CryptoRechargeDailyReportRow::getReportDate, row -> row,
                        (a, b) -> a, LinkedHashMap::new));

        List<LocalDate> dates = new ArrayList<>();
        LocalDate cursor = endAt.toLocalDate().minusDays(1);
        LocalDate startDate = startAt.toLocalDate();
        while (!cursor.isBefore(startDate)) {
            dates.add(cursor);
            cursor = cursor.minusDays(1);
        }

        List<AdminRechargeReportVO> allRecords = dates.stream()
                .map(date -> buildRechargeReportVO(date, fiatMap.get(date), usdtMap.get(date)))
                .collect(Collectors.toList());

        int pageNum = query.getPageNum() == null || query.getPageNum() < 1 ? 1 : query.getPageNum();
        int pageSize = query.getPageSize() == null || query.getPageSize() < 1 ? 20 : query.getPageSize();
        int fromIndex = Math.min((pageNum - 1) * pageSize, allRecords.size());
        int toIndex = Math.min(fromIndex + pageSize, allRecords.size());
        return PageResult.of(allRecords.size(), allRecords.subList(fromIndex, toIndex));
    }

    @Override
    public PageResult<AdminOrderSummaryVO> listCryptoRecharge(AdminOrderQueryDTO query) {
        LambdaQueryWrapper<CryptoRecharge> wrapper = new LambdaQueryWrapper<>();
        if (query.getUserId() != null) {
            wrapper.eq(CryptoRecharge::getUserId, query.getUserId());
        }
        if (query.getStatus() != null) {
            wrapper.eq(CryptoRecharge::getStatus, query.getStatus());
        }
        wrapper.orderByDesc(CryptoRecharge::getCreatedAt);
        Page<CryptoRecharge> page = cryptoRechargeMapper.selectPage(
                new Page<>(query.getPageNum(), query.getPageSize()), wrapper);
        List<AdminOrderSummaryVO> records = page.getRecords().stream()
                .map(item -> AdminOrderSummaryVO.builder()
                        .orderNo(item.getRechargeNo())
                        .userId(item.getUserId())
                        .bizType("CRYPTO_RECHARGE")
                        .amount(item.getAmount())
                        .status(item.getStatus())
                        .extraInfo("confirmations=" + item.getConfirmations())
                        .createdAt(item.getCreatedAt())
                        .build())
                .collect(Collectors.toList());
        return PageResult.of(page.getTotal(), records);
    }

    @Override
    public PageResult<AdminOrderSummaryVO> listCryptoWithdraw(AdminOrderQueryDTO query) {
        LambdaQueryWrapper<CryptoWithdraw> wrapper = new LambdaQueryWrapper<>();
        if (query.getUserId() != null) {
            wrapper.eq(CryptoWithdraw::getUserId, query.getUserId());
        }
        if (query.getStatus() != null) {
            wrapper.eq(CryptoWithdraw::getStatus, query.getStatus());
        }
        wrapper.orderByDesc(CryptoWithdraw::getCreatedAt);
        Page<CryptoWithdraw> page = cryptoWithdrawMapper.selectPage(
                new Page<>(query.getPageNum(), query.getPageSize()), wrapper);
        List<AdminOrderSummaryVO> records = page.getRecords().stream()
                .map(item -> AdminOrderSummaryVO.builder()
                        .orderNo(item.getWithdrawNo())
                        .userId(item.getUserId())
                        .bizType("CRYPTO_WITHDRAW")
                        .amount(item.getAmount())
                        .status(item.getStatus())
                        .statusDesc(CryptoWithdrawStatus.fromCode(item.getStatus()).getDesc())
                        .extraInfo(item.getTxHash())
                        .createdAt(item.getCreatedAt())
                        .build())
                .collect(Collectors.toList());
        return PageResult.of(page.getTotal(), records);
    }

    @Override
    public PageResult<AdminWithdrawVO> listFiatWithdraw(AdminOrderQueryDTO query) {
        LambdaQueryWrapper<WithdrawOrder> wrapper = buildWithdrawWrapper(query);
        Page<WithdrawOrder> page = withdrawOrderMapper.selectPage(
                new Page<>(query.getPageNum(), query.getPageSize()), wrapper);
        List<AdminWithdrawVO> records = page.getRecords().stream()
                .map(this::toFiatWithdrawVO)
                .collect(Collectors.toList());
        return PageResult.of(page.getTotal(), records);
    }

    @Override
    public AdminWithdrawDetailVO getFiatWithdrawDetail(String orderNo) {
        WithdrawOrder order = withdrawOrderMapper.selectByOrderNo(orderNo);
        if (order == null) {
            throw new BizException(ResultCodeEnum.ORDER_NOT_FOUND);
        }
        return toFiatWithdrawDetail(order);
    }

    @Override
    public List<AdminWithdrawVO> listPendingWithdrawAudits(AdminOrderQueryDTO query) {
        Integer status = query.getStatus() != null
                ? query.getStatus()
                : WithdrawOrderStatus.PENDING_AUDIT.getCode();

        LambdaQueryWrapper<WithdrawOrder> fiatWrapper = new LambdaQueryWrapper<>();
        fiatWrapper.eq(WithdrawOrder::getStatus, status);
        if (query.getUserId() != null) {
            fiatWrapper.eq(WithdrawOrder::getUserId, query.getUserId());
        }
        if (StringUtils.hasText(query.getOrderNo())) {
            fiatWrapper.eq(WithdrawOrder::getOrderNo, query.getOrderNo());
        }
        fiatWrapper.orderByDesc(WithdrawOrder::getCreatedAt);

        LambdaQueryWrapper<CryptoWithdraw> cryptoWrapper = new LambdaQueryWrapper<>();
        cryptoWrapper.eq(CryptoWithdraw::getStatus, status);
        if (query.getUserId() != null) {
            cryptoWrapper.eq(CryptoWithdraw::getUserId, query.getUserId());
        }
        if (StringUtils.hasText(query.getOrderNo())) {
            cryptoWrapper.eq(CryptoWithdraw::getWithdrawNo, query.getOrderNo());
        }
        cryptoWrapper.orderByDesc(CryptoWithdraw::getCreatedAt);

        List<AdminWithdrawVO> fiatRecords = withdrawOrderMapper.selectList(fiatWrapper).stream()
                .map(this::toFiatWithdrawVO)
                .collect(Collectors.toList());
        List<AdminWithdrawVO> cryptoRecords = cryptoWithdrawMapper.selectList(cryptoWrapper).stream()
                .map(this::toCryptoWithdrawVO)
                .collect(Collectors.toList());

        return Stream.concat(fiatRecords.stream(), cryptoRecords.stream())
                .sorted(Comparator.comparing(AdminWithdrawVO::getCreatedAt,
                        Comparator.nullsLast(Comparator.reverseOrder())))
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AdminActionResultVO auditWithdraw(AdminWithdrawAuditDTO request, Long operatorId) {
        String withdrawType = request.getWithdrawType().toUpperCase();
        String action = request.getAction().toUpperCase();
        if ("FIAT".equals(withdrawType)) {
            return auditFiatWithdraw(request.getOrderNo(), action, request.getRemark(), operatorId);
        }
        if ("USDT".equals(withdrawType)) {
            return auditCryptoWithdraw(request.getOrderNo(), action, request.getRemark(), operatorId);
        }
        throw new BizException(ResultCodeEnum.PARAM_ERROR, "提款类型无效");
    }

    @Override
    public AdminActionResultVO resendCryptoCallback(String rechargeNo) {
        CryptoRecharge recharge = cryptoRechargeMapper.selectOne(new LambdaQueryWrapper<CryptoRecharge>()
                .eq(CryptoRecharge::getRechargeNo, rechargeNo));
        if (recharge == null) {
            throw new BizException(ResultCodeEnum.ORDER_NOT_FOUND);
        }
        String timestamp = String.valueOf(System.currentTimeMillis());
        CryptoRechargeCallbackDTO callback = new CryptoRechargeCallbackDTO();
        callback.setAddress(recharge.getToAddress());
        callback.setTxHash(recharge.getTxHash());
        callback.setChain(recharge.getChainType());
        callback.setAmount(recharge.getAmount());
        callback.setConfirmations(recharge.getConfirmations() != null ? recharge.getConfirmations()
                : recharge.getRequiredConfirmations());
        callback.setStatus("CONFIRMED");
        callback.setTimestamp(timestamp);
        String content = CryptoSignUtil.buildSignContent(callback.getAddress(), callback.getTxHash(),
                callback.getChain(), callback.getAmount(), callback.getConfirmations(),
                callback.getStatus(), callback.getTimestamp());
        callback.setSign(CryptoSignUtil.sign(cryptoProperties.getApiKey(), content));
        cryptoService.handleRechargeCallback(callback);
        return AdminActionResultVO.builder().success(true).message("链上回调已重推").build();
    }

    @Override
    public PageResult<AdminOrderSummaryVO> listSportsbookOrders(AdminOrderQueryDTO query) {
        LambdaQueryWrapper<BetOrder> wrapper = buildBetOrderWrapper(query);
        Page<BetOrder> page = betOrderMapper.selectPage(new Page<>(query.getPageNum(), query.getPageSize()), wrapper);
        List<AdminOrderSummaryVO> records = page.getRecords().stream()
                .map(order -> AdminOrderSummaryVO.builder()
                        .orderNo(order.getOrderNo())
                        .userId(order.getUserId())
                        .bizType("SPORT_BET")
                        .amount(order.getTotalStake())
                        .winAmount(order.getActualWin())
                        .status(order.getStatus())
                        .createdAt(order.getCreatedAt())
                        .build())
                .collect(Collectors.toList());
        return PageResult.of(page.getTotal(), records);
    }

    @Override
    public Map<String, Object> getSportsbookDetail(String orderNo) {
        BetOrder order = betOrderMapper.selectByOrderNo(orderNo);
        if (order == null) {
            throw new BizException(ResultCodeEnum.ORDER_NOT_FOUND);
        }
        List<BetDetail> details = betDetailMapper.selectByOrderNo(orderNo);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("order", order);
        result.put("details", details);
        if (!details.isEmpty() && details.get(0).getMatchId() != null) {
            MatchInfo match = matchInfoMapper.selectById(details.get(0).getMatchId());
            result.put("match", match);
        }
        return result;
    }

    @Override
    public AdminActionResultVO resettleSportsbook(AdminResettleDTO request) {
        List<BetDetail> details = betDetailMapper.selectByOrderNo(request.getOrderNo());
        if (details == null || details.isEmpty()) {
            throw new BizException(ResultCodeEnum.ORDER_NOT_FOUND, "投注明细不存在");
        }
        Long matchId = details.get(0).getMatchId();
        sportsbookService.settleByMatch(matchId);
        return AdminActionResultVO.builder().success(true).message("体育订单已触发重结算").build();
    }

    @Override
    public PageResult<MatchVO> listAdminMatches(AdminMatchQueryDTO query) {
        MatchQueryDTO matchQuery = new MatchQueryDTO();
        matchQuery.setSportType(query.getSportType());
        matchQuery.setMatchStatus(query.getMatchStatus());
        matchQuery.setLeagueName(query.getLeagueName());
        matchQuery.setPageNum(query.getPageNum());
        matchQuery.setPageSize(query.getPageSize());
        if (!StringUtils.hasText(query.getHomeTeam())) {
            return sportsbookService.listMatches(matchQuery);
        }
        LambdaQueryWrapper<MatchInfo> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(query.getSportType())) {
            wrapper.eq(MatchInfo::getSportType, query.getSportType());
        }
        if (StringUtils.hasText(query.getMatchStatus())) {
            wrapper.eq(MatchInfo::getMatchStatus, MatchStatus.fromName(query.getMatchStatus()).getCode());
        }
        if (StringUtils.hasText(query.getLeagueName())) {
            wrapper.like(MatchInfo::getLeagueName, query.getLeagueName());
        }
        wrapper.like(MatchInfo::getHomeTeam, query.getHomeTeam());
        wrapper.orderByAsc(MatchInfo::getStartTime);
        Page<MatchInfo> page = matchInfoMapper.selectPage(
                new Page<>(query.getPageNum(), query.getPageSize()), wrapper);
        List<MatchVO> records = page.getRecords().stream()
                .map(this::toAdminMatchVO)
                .collect(Collectors.toList());
        return PageResult.of(page.getTotal(), records);
    }

    @Override
    public MatchVO getAdminMatchDetail(Long matchId) {
        return sportsbookService.getMatchDetail(matchId);
    }

    @Override
    public PageResult<AdminOddsVO> listAdminOdds(AdminOddsQueryDTO query) {
        LambdaQueryWrapper<OddsInfo> wrapper = buildOddsWrapper(query);
        Page<OddsInfo> page = oddsInfoMapper.selectPage(
                new Page<>(query.getPageNum(), query.getPageSize()), wrapper);
        List<AdminOddsVO> records = page.getRecords().stream()
                .map(this::toAdminOddsVO)
                .collect(Collectors.toList());
        return PageResult.of(page.getTotal(), records);
    }

    @Override
    public List<AdminMarketSummaryVO> listAdminMarkets(AdminOddsQueryDTO query) {
        LambdaQueryWrapper<OddsInfo> wrapper = buildOddsWrapper(query);
        List<OddsInfo> oddsList = oddsInfoMapper.selectList(wrapper);
        Map<String, AdminMarketSummaryVO> grouped = new LinkedHashMap<>();
        for (OddsInfo odds : oddsList) {
            String key = odds.getMatchId() + ":" + odds.getMarketType();
            AdminMarketSummaryVO summary = grouped.computeIfAbsent(key, ignored -> {
                MatchInfo match = matchInfoMapper.selectById(odds.getMatchId());
                MarketType marketType = MarketType.fromCode(odds.getMarketType());
                return AdminMarketSummaryVO.builder()
                        .matchId(odds.getMatchId())
                        .leagueName(match != null ? match.getLeagueName() : null)
                        .homeTeam(match != null ? match.getHomeTeam() : null)
                        .awayTeam(match != null ? match.getAwayTeam() : null)
                        .marketType(odds.getMarketType())
                        .marketTypeDesc(marketType.getDesc())
                        .oddsCount(0L)
                        .openCount(0L)
                        .suspendedCount(0L)
                        .closedCount(0L)
                        .build();
            });
            summary.setOddsCount(summary.getOddsCount() + 1);
            if (Objects.equals(odds.getStatus(), OddsStatus.OPEN.getCode())) {
                summary.setOpenCount(summary.getOpenCount() + 1);
            } else if (Objects.equals(odds.getStatus(), OddsStatus.SUSPENDED.getCode())) {
                summary.setSuspendedCount(summary.getSuspendedCount() + 1);
            } else if (Objects.equals(odds.getStatus(), OddsStatus.CLOSED.getCode())) {
                summary.setClosedCount(summary.getClosedCount() + 1);
            }
        }
        return new ArrayList<>(grouped.values());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AdminActionResultVO updateAdminMatchStatus(AdminMatchStatusUpdateDTO request) {
        MatchInfo match = matchInfoMapper.selectById(request.getMatchId());
        if (match == null) {
            throw new BizException(ResultCodeEnum.PARAM_ERROR, "赛事不存在");
        }
        MatchStatus status = MatchStatus.fromName(request.getMatchStatus());
        match.setMatchStatus(status.getCode());
        if (request.getBetStatus() != null) {
            match.setBetStatus(request.getBetStatus());
        }
        if (request.getHomeScore() != null) {
            match.setHomeScore(request.getHomeScore());
        }
        if (request.getAwayScore() != null) {
            match.setAwayScore(request.getAwayScore());
        }
        match.setUpdatedAt(LocalDateTime.now());
        matchInfoMapper.updateById(match);
        oddsPushService.pushMatchUpdate(MatchUpdatePayload.builder()
                .matchId(match.getId())
                .matchStatus(status.getName())
                .homeScore(match.getHomeScore())
                .awayScore(match.getAwayScore())
                .build());
        return AdminActionResultVO.builder().success(true).message("赛事状态已更新").build();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AdminActionResultVO updateAdminOdds(AdminOddsUpdateDTO request) {
        OddsInfo odds = oddsInfoMapper.selectByIdForUpdate(request.getOddsId());
        if (odds == null) {
            throw new BizException(ResultCodeEnum.PARAM_ERROR, "赔率不存在");
        }
        BigDecimal prevOdds = odds.getOdds();
        if (request.getOdds() != null) {
            odds.setOdds(request.getOdds());
        }
        if (request.getStatus() != null) {
            odds.setStatus(request.getStatus());
        }
        odds.setVersion(odds.getVersion() + 1);
        odds.setUpdatedAt(LocalDateTime.now());
        oddsInfoMapper.updateById(odds);
        oddsPushService.pushOddsUpdate(OddsUpdatePayload.builder()
                .matchId(odds.getMatchId())
                .oddsId(odds.getId())
                .market(odds.getMarketType())
                .selection(odds.getSelection())
                .odds(odds.getOdds())
                .prevOdds(prevOdds)
                .version(odds.getVersion())
                .build());
        return AdminActionResultVO.builder().success(true).message("赔率已更新").build();
    }

    @Override
    public AdminOddsPushStatusVO getOddsPushStatus() {
        MatchScheduler scheduler = matchSchedulerProvider.getIfAvailable();
        return AdminOddsPushStatusVO.builder()
                .activeConnections(oddsPushService.activeConnections())
                .simulatorEnabled(sportsbookProperties.isSimulatorEnabled())
                .schedulerStatus(scheduler != null ? scheduler.status() : null)
                .build();
    }

    @Override
    public PageResult<AdminOrderSummaryVO> listCasinoOrders(AdminOrderQueryDTO query) {
        LambdaQueryWrapper<CasinoBetOrder> wrapper = new LambdaQueryWrapper<>();
        applyCommonOrderFilter(wrapper, query, CasinoBetOrder::getUserId, CasinoBetOrder::getOrderNo,
                CasinoBetOrder::getStatus, CasinoBetOrder::getCreatedAt);
        Page<CasinoBetOrder> page = casinoBetOrderMapper.selectPage(
                new Page<>(query.getPageNum(), query.getPageSize()), wrapper);
        List<AdminOrderSummaryVO> records = page.getRecords().stream()
                .map(order -> AdminOrderSummaryVO.builder()
                        .orderNo(order.getOrderNo())
                        .userId(order.getUserId())
                        .bizType("CASINO_BET")
                        .amount(order.getTotalStake())
                        .winAmount(order.getWinAmount())
                        .status(order.getStatus())
                        .extraInfo("roundNo=" + order.getRoundNo())
                        .createdAt(order.getCreatedAt())
                        .build())
                .collect(Collectors.toList());
        return PageResult.of(page.getTotal(), records);
    }

    @Override
    public AdminActionResultVO resettleCasino(AdminResettleDTO request) {
        CasinoBetOrder order = casinoBetOrderMapper.selectByOrderNo(request.getOrderNo());
        if (order == null) {
            throw new BizException(ResultCodeEnum.ORDER_NOT_FOUND);
        }
        CasinoSettlement settlement = casinoSettlementMapper.selectByOrderNo(request.getOrderNo());
        String gameResult = settlement != null ? settlement.getGameResult() : order.getSettleResult();
        if (!StringUtils.hasText(gameResult)) {
            throw new BizException(ResultCodeEnum.PARAM_ERROR, "缺少开奖结果，无法重结算");
        }
        casinoService.settleByRound(order.getTableId(), order.getRoundNo(), gameResult,
                "ADMIN-RESETTLE-" + request.getOrderNo());
        return AdminActionResultVO.builder().success(true).message("百家乐订单已触发重结算").build();
    }

    @Override
    public PageResult<AdminOrderSummaryVO> listSlotOrders(AdminOrderQueryDTO query) {
        LambdaQueryWrapper<SlotSpinRecord> wrapper = new LambdaQueryWrapper<>();
        if (query.getUserId() != null) {
            wrapper.eq(SlotSpinRecord::getUserId, query.getUserId());
        }
        if (StringUtils.hasText(query.getOrderNo())) {
            wrapper.eq(SlotSpinRecord::getSpinNo, query.getOrderNo());
        }
        if (query.getStatus() != null) {
            wrapper.eq(SlotSpinRecord::getStatus, query.getStatus());
        }
        wrapper.orderByDesc(SlotSpinRecord::getCreatedAt);
        Page<SlotSpinRecord> page = slotSpinRecordMapper.selectPage(
                new Page<>(query.getPageNum(), query.getPageSize()), wrapper);
        List<AdminOrderSummaryVO> records = page.getRecords().stream()
                .map(record -> AdminOrderSummaryVO.builder()
                        .orderNo(record.getSpinNo())
                        .userId(record.getUserId())
                        .bizType(record.getIsFreeSpin() != null && record.getIsFreeSpin() == 1 ? "FREE_SPIN" : "SLOT_SPIN")
                        .amount(record.getBetAmount())
                        .winAmount(record.getWinAmount())
                        .status(record.getStatus())
                        .extraInfo(record.getResultSymbols())
                        .createdAt(record.getCreatedAt())
                        .build())
                .collect(Collectors.toList());
        return PageResult.of(page.getTotal(), records);
    }

    @Override
    public AdminActionResultVO resettleSlot(AdminResettleDTO request) {
        SlotSpinRecord record = slotSpinRecordMapper.selectBySpinNo(request.getOrderNo());
        if (record == null) {
            throw new BizException(ResultCodeEnum.ORDER_NOT_FOUND);
        }
        ResultCallbackDTO callback = new ResultCallbackDTO();
        callback.setSessionId(record.getSessionId());
        callback.setSpinId(record.getSpinNo());
        callback.setResult(record.getIsFreeSpin() != null && record.getIsFreeSpin() == 1 ? "FREE_SPIN" : "NORMAL");
        callback.setWinAmount(record.getWinAmount() != null ? record.getWinAmount() : BigDecimal.ZERO);
        callback.setTimestamp(String.valueOf(System.currentTimeMillis()));
        callback.setSign("compensate-internal");
        slotService.settleSpin(callback);
        return AdminActionResultVO.builder().success(true).message("老虎机已触发重新派奖").build();
    }

    @Override
    public PageResult<AdminOrderSummaryVO> listLotteryOrders(AdminOrderQueryDTO query) {
        LambdaQueryWrapper<LotteryOrder> wrapper = new LambdaQueryWrapper<>();
        applyCommonOrderFilter(wrapper, query, LotteryOrder::getUserId, LotteryOrder::getOrderNo,
                LotteryOrder::getStatus, LotteryOrder::getCreatedAt);
        Page<LotteryOrder> page = lotteryOrderMapper.selectPage(
                new Page<>(query.getPageNum(), query.getPageSize()), wrapper);
        List<AdminOrderSummaryVO> records = page.getRecords().stream()
                .map(order -> AdminOrderSummaryVO.builder()
                        .orderNo(order.getOrderNo())
                        .userId(order.getUserId())
                        .bizType("LOTTERY_BET")
                        .amount(order.getAmount())
                        .winAmount(order.getPrizeAmount())
                        .status(order.getStatus())
                        .extraInfo("period=" + order.getPeriod())
                        .createdAt(order.getCreatedAt())
                        .build())
                .collect(Collectors.toList());
        return PageResult.of(page.getTotal(), records);
    }

    @Override
    public PageResult<AdminOrderSummaryVO> listLotteryChase(AdminOrderQueryDTO query) {
        LambdaQueryWrapper<LotteryChase> wrapper = new LambdaQueryWrapper<>();
        if (query.getUserId() != null) {
            wrapper.eq(LotteryChase::getUserId, query.getUserId());
        }
        if (StringUtils.hasText(query.getOrderNo())) {
            wrapper.eq(LotteryChase::getChaseNo, query.getOrderNo());
        }
        wrapper.orderByDesc(LotteryChase::getCreatedAt);
        Page<LotteryChase> page = lotteryChaseMapper.selectPage(
                new Page<>(query.getPageNum(), query.getPageSize()), wrapper);
        List<AdminOrderSummaryVO> records = page.getRecords().stream()
                .map(chase -> AdminOrderSummaryVO.builder()
                        .orderNo(chase.getChaseNo())
                        .userId(chase.getUserId())
                        .bizType("LOTTERY_CHASE")
                        .amount(chase.getAmountPerPeriod())
                        .status(chase.getStatus())
                        .extraInfo("remaining=" + chase.getRemainingPeriods())
                        .createdAt(chase.getCreatedAt())
                        .build())
                .collect(Collectors.toList());
        return PageResult.of(page.getTotal(), records);
    }

    @Override
    public AdminActionResultVO resettleLottery(AdminResettleDTO request) {
        LotteryOrder order = lotteryOrderMapper.selectByOrderNo(request.getOrderNo());
        if (order == null) {
            throw new BizException(ResultCodeEnum.ORDER_NOT_FOUND);
        }
        LotteryIssue issue = lotteryIssueMapper.selectOne(new LambdaQueryWrapper<LotteryIssue>()
                .eq(LotteryIssue::getIssueNo, order.getPeriod()));
        if (issue == null || !StringUtils.hasText(issue.getDrawNumbers())) {
            throw new BizException(ResultCodeEnum.PARAM_ERROR, "期号未开奖，无法重结算");
        }
        lotteryService.settleByIssue(order.getPeriod(), issue.getDrawNumbers(), "ADMIN-RESETTLE-" + request.getOrderNo());
        return AdminActionResultVO.builder().success(true).message("彩票订单已触发重新派奖").build();
    }

    @Override
    public PageResult<AdminAgentVO> listAgents(AdminOrderQueryDTO query) {
        LambdaQueryWrapper<AgentInfo> wrapper = new LambdaQueryWrapper<>();
        if (query.getUserId() != null) {
            wrapper.eq(AgentInfo::getUserId, query.getUserId());
        }
        wrapper.orderByDesc(AgentInfo::getId);
        Page<AgentInfo> page = agentInfoMapper.selectPage(new Page<>(query.getPageNum(), query.getPageSize()), wrapper);
        List<AdminAgentVO> records = page.getRecords().stream()
                .map(agent -> AdminAgentVO.builder()
                        .agentId(agent.getId())
                        .userId(agent.getUserId())
                        .agentCode(agent.getAgentCode())
                        .agentLevel(agent.getAgentLevel())
                        .parentAgentId(agent.getParentAgentId())
                        .agentPath(agent.getAgentPath())
                        .teamCount(agent.getTeamCount())
                        .totalBetAmount(agent.getTotalBetAmount())
                        .totalCommission(agent.getTotalCommission())
                        .build())
                .collect(Collectors.toList());
        return PageResult.of(page.getTotal(), records);
    }

    @Override
    public PageResult<AdminAgentReportVO> listAgentReports(AdminOrderQueryDTO query) {
        LambdaQueryWrapper<AgentReport> wrapper = new LambdaQueryWrapper<>();
        wrapper.orderByDesc(AgentReport::getReportDate);
        Page<AgentReport> page = agentReportMapper.selectPage(new Page<>(query.getPageNum(), query.getPageSize()), wrapper);
        List<AdminAgentReportVO> records = page.getRecords().stream()
                .map(report -> {
                    AgentInfo agent = agentInfoMapper.selectById(report.getAgentId());
                    return AdminAgentReportVO.builder()
                            .agentId(report.getAgentId())
                            .agentCode(agent != null ? agent.getAgentCode() : null)
                            .reportDate(report.getReportDate())
                            .betUserCount(report.getBetUserCount())
                            .betAmount(report.getBetAmount())
                            .winLossAmount(report.getWinLossAmount())
                            .commissionAmount(report.getCommissionAmount())
                            .build();
                })
                .collect(Collectors.toList());
        return PageResult.of(page.getTotal(), records);
    }

    @Override
    public PageResult<AdminOrderSummaryVO> listAgentCommissions(AdminOrderQueryDTO query) {
        LambdaQueryWrapper<CommissionRecord> wrapper = new LambdaQueryWrapper<>();
        if (query.getUserId() != null) {
            wrapper.eq(CommissionRecord::getUserId, query.getUserId());
        }
        wrapper.orderByDesc(CommissionRecord::getCreatedAt);
        Page<CommissionRecord> page = commissionRecordMapper.selectPage(
                new Page<>(query.getPageNum(), query.getPageSize()), wrapper);
        List<AdminOrderSummaryVO> records = page.getRecords().stream()
                .map(record -> AdminOrderSummaryVO.builder()
                        .orderNo(record.getCommissionNo())
                        .userId(record.getUserId())
                        .bizType("AGENT_COMMISSION")
                        .amount(record.getCommissionAmount())
                        .status(record.getStatus())
                        .statusDesc(record.getStatus() != null && record.getStatus() == CommissionStatus.SETTLED.getCode()
                                ? CommissionStatus.SETTLED.getDesc() : CommissionStatus.PENDING.getDesc())
                        .extraInfo(record.getSourceOrderNo())
                        .createdAt(record.getCreatedAt())
                        .build())
                .collect(Collectors.toList());
        return PageResult.of(page.getTotal(), records);
    }

    @Override
    public List<AdminAgentTeamNodeVO> getAgentTeamTree(AdminOrderQueryDTO query) {
        if (query.getUserId() != null) {
            AgentInfo agent = agentInfoMapper.selectByUserId(query.getUserId());
            if (agent != null) {
                return List.of(buildAgentTeamNode(agent));
            }
            AgentRelation relation = agentRelationMapper.selectByUserId(query.getUserId());
            if (relation != null) {
                AgentInfo boundAgent = agentInfoMapper.selectById(relation.getAgentId());
                if (boundAgent != null) {
                    return List.of(buildAgentTeamNode(boundAgent));
                }
            }
            return List.of();
        }
        AgentInfo master = agentInfoMapper.selectById(1L);
        if (master == null) {
            return agentInfoMapper.selectByParentAgentId(null).stream()
                    .map(this::buildAgentTeamNode)
                    .collect(Collectors.toList());
        }
        return List.of(buildAgentTeamNode(master));
    }

    @Override
    public List<AdminAgentWithdrawVO> listAgentWithdrawAudits(AdminOrderQueryDTO query) {
        List<Long> agentUserIds = resolveAgentUserIds(query.getUserId());
        if (agentUserIds.isEmpty()) {
            return List.of();
        }
        Integer status = query.getStatus() != null
                ? query.getStatus()
                : WithdrawOrderStatus.PENDING_AUDIT.getCode();

        LambdaQueryWrapper<WithdrawOrder> fiatWrapper = new LambdaQueryWrapper<>();
        fiatWrapper.in(WithdrawOrder::getUserId, agentUserIds);
        fiatWrapper.eq(WithdrawOrder::getStatus, status);
        if (StringUtils.hasText(query.getOrderNo())) {
            fiatWrapper.eq(WithdrawOrder::getOrderNo, query.getOrderNo());
        }
        fiatWrapper.orderByDesc(WithdrawOrder::getCreatedAt);

        LambdaQueryWrapper<CryptoWithdraw> cryptoWrapper = new LambdaQueryWrapper<>();
        cryptoWrapper.in(CryptoWithdraw::getUserId, agentUserIds);
        cryptoWrapper.eq(CryptoWithdraw::getStatus, status);
        if (StringUtils.hasText(query.getOrderNo())) {
            cryptoWrapper.eq(CryptoWithdraw::getWithdrawNo, query.getOrderNo());
        }
        cryptoWrapper.orderByDesc(CryptoWithdraw::getCreatedAt);

        List<AdminAgentWithdrawVO> fiatRecords = withdrawOrderMapper.selectList(fiatWrapper).stream()
                .map(this::toAgentWithdrawVO)
                .collect(Collectors.toList());
        List<AdminAgentWithdrawVO> cryptoRecords = cryptoWithdrawMapper.selectList(cryptoWrapper).stream()
                .map(this::toAgentCryptoWithdrawVO)
                .collect(Collectors.toList());

        return Stream.concat(fiatRecords.stream(), cryptoRecords.stream())
                .sorted(Comparator.comparing(AdminAgentWithdrawVO::getCreatedAt,
                        Comparator.nullsLast(Comparator.reverseOrder())))
                .collect(Collectors.toList());
    }

    @Override
    public List<Map<String, Object>> listActivities() {
        return activityConfigMapper.selectList(new LambdaQueryWrapper<ActivityConfig>()
                        .orderByDesc(ActivityConfig::getCreatedAt))
                .stream()
                .map(config -> {
                    Map<String, Object> item = new HashMap<>();
                    item.put("activityId", config.getId());
                    item.put("activityCode", config.getActivityCode());
                    item.put("activityName", config.getActivityName());
                    item.put("activityType", config.getActivityType());
                    item.put("status", config.getStatus());
                    item.put("budget", config.getBudget());
                    item.put("usedBudget", config.getUsedBudget());
                    item.put("startTime", config.getStartTime());
                    item.put("endTime", config.getEndTime());
                    return item;
                })
                .collect(Collectors.toList());
    }

    @Override
    public PageResult<RewardVO> listActivityRewards(AdminOrderQueryDTO query) {
        LambdaQueryWrapper<RewardRecord> wrapper = new LambdaQueryWrapper<>();
        if (query.getUserId() != null) {
            wrapper.eq(RewardRecord::getUserId, query.getUserId());
        }
        wrapper.orderByDesc(RewardRecord::getCreatedAt);
        Page<RewardRecord> page = rewardRecordMapper.selectPage(
                new Page<>(query.getPageNum(), query.getPageSize()), wrapper);
        List<RewardVO> records = page.getRecords().stream().map(record -> {
            ActivityConfig config = activityConfigMapper.selectById(record.getActivityId());
            RewardStatus status = record.getStatus() == RewardStatus.SETTLED.getCode()
                    ? RewardStatus.SETTLED : RewardStatus.PENDING;
            return RewardVO.builder()
                    .rewardNo(record.getRewardNo())
                    .activityCode(config != null ? config.getActivityCode() : null)
                    .activityName(config != null ? config.getActivityName() : null)
                    .rewardType(record.getRewardType())
                    .rewardAmount(record.getRewardAmount())
                    .turnoverRequirement(record.getTurnoverRequirement())
                    .turnoverCompleted(record.getTurnoverCompleted())
                    .status(record.getStatus())
                    .statusDesc(status.getDesc())
                    .claimDate(record.getClaimDate())
                    .rewardedAt(record.getRewardedAt())
                    .build();
        }).collect(Collectors.toList());
        return PageResult.of(page.getTotal(), records);
    }

    @Override
    public AdminActionResultVO reissueActivityReward(AdminRewardReissueDTO request) {
        activityService.compensateReward(request.getRewardNo());
        return AdminActionResultVO.builder().success(true).message("活动奖励已补发").build();
    }

    @Override
    public AdminActivityDetailVO getAdminActivityByType(String activityType) {
        ActivityType type = ActivityType.fromCode(activityType);
        ActivityConfig config = activityConfigMapper.selectOne(new LambdaQueryWrapper<ActivityConfig>()
                .eq(ActivityConfig::getActivityType, type.getCode())
                .orderByDesc(ActivityConfig::getCreatedAt)
                .last("LIMIT 1"));
        if (config == null) {
            throw new BizException(ResultCodeEnum.PARAM_ERROR, "活动配置不存在");
        }
        return toAdminActivityDetailVO(config);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AdminActionResultVO updateAdminActivity(AdminActivityUpdateDTO request) {
        ActivityConfig config = activityConfigMapper.selectById(request.getActivityId());
        if (config == null) {
            throw new BizException(ResultCodeEnum.PARAM_ERROR, "活动不存在");
        }
        if (request.getDescription() != null) {
            config.setDescription(request.getDescription());
        }
        if (request.getRulesJson() != null) {
            config.setRulesJson(request.getRulesJson());
        }
        if (request.getStartTime() != null) {
            config.setStartTime(request.getStartTime());
        }
        if (request.getEndTime() != null) {
            config.setEndTime(request.getEndTime());
        }
        if (request.getBudget() != null) {
            config.setBudget(request.getBudget());
        }
        if (request.getStatus() != null) {
            config.setStatus(request.getStatus());
        }
        config.setUpdatedAt(LocalDateTime.now());
        activityConfigMapper.updateById(config);
        return AdminActionResultVO.builder().success(true).message("活动配置已更新").build();
    }

    @Override
    public PageResult<AdminActivityRecordVO> listAdminActivityRecords(AdminActivityQueryDTO query) {
        ActivityConfig config = resolveActivityConfig(query);
        LambdaQueryWrapper<ActivityRecord> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(ActivityRecord::getActivityId, config.getId());
        if (query.getUserId() != null) {
            wrapper.eq(ActivityRecord::getUserId, query.getUserId());
        }
        wrapper.orderByDesc(ActivityRecord::getCreatedAt);
        Page<ActivityRecord> page = activityRecordMapper.selectPage(
                new Page<>(query.getPageNum(), query.getPageSize()), wrapper);
        List<AdminActivityRecordVO> records = page.getRecords().stream()
                .map(record -> toAdminActivityRecordVO(record, config))
                .collect(Collectors.toList());
        return PageResult.of(page.getTotal(), records);
    }

    @Override
    public PageResult<AdminCheckInRecordVO> listAdminCheckInRecords(AdminActivityQueryDTO query) {
        LambdaQueryWrapper<CheckInRecord> wrapper = new LambdaQueryWrapper<>();
        if (query.getUserId() != null) {
            wrapper.eq(CheckInRecord::getUserId, query.getUserId());
        }
        wrapper.orderByDesc(CheckInRecord::getCheckInDate);
        Page<CheckInRecord> page = checkInRecordMapper.selectPage(
                new Page<>(query.getPageNum(), query.getPageSize()), wrapper);
        List<AdminCheckInRecordVO> records = page.getRecords().stream()
                .map(this::toAdminCheckInRecordVO)
                .collect(Collectors.toList());
        return PageResult.of(page.getTotal(), records);
    }

    @Override
    public PageResult<AdminRiskUserVO> listRiskUsers(AdminRiskQueryDTO query) {
        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<>();
        if (query.getUserId() != null) {
            wrapper.eq(User::getId, query.getUserId());
        }
        Page<User> page = userMapper.selectPage(new Page<>(query.getPageNum(), query.getPageSize()), wrapper);
        List<AdminRiskUserVO> records = page.getRecords().stream()
                .map(user -> buildRiskUser(user, query))
                .filter(item -> item.getRiskTags() != null && !item.getRiskTags().isEmpty())
                .collect(Collectors.toList());
        return PageResult.of((long) records.size(), records);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AdminActionResultVO riskFreeze(AdminUserActionDTO request) {
        return freezeUser(request);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AdminActionResultVO riskUnfreeze(AdminUserActionDTO request) {
        return unfreezeUser(request);
    }

    @Override
    public AdminDashboardVO getDashboard() {
        LocalDateTime start = startOfToday();
        LocalDateTime end = startOfTomorrow();

        Long todayNewUsers = userMapper.selectCount(new LambdaQueryWrapper<User>()
                .ge(User::getCreatedAt, start)
                .lt(User::getCreatedAt, end));
        Long totalUsers = userMapper.selectCount(new LambdaQueryWrapper<>());
        Long frozenUserCount = userMapper.selectCount(new LambdaQueryWrapper<User>()
                .eq(User::getStatus, UserStatus.FROZEN.getCode()));

        QueryWrapper<RechargeOrder> fiatSumWrapper = new QueryWrapper<>();
        fiatSumWrapper.select("IFNULL(SUM(actual_amount), 0) AS total")
                .ge("created_at", start)
                .lt("created_at", end)
                .eq("status", RechargeOrderStatus.SUCCESS.getCode());
        BigDecimal todayFiatRechargeAmount = extractSum(rechargeOrderMapper.selectMaps(fiatSumWrapper));
        Long todayFiatRechargeCount = rechargeOrderMapper.selectCount(new LambdaQueryWrapper<RechargeOrder>()
                .ge(RechargeOrder::getCreatedAt, start)
                .lt(RechargeOrder::getCreatedAt, end)
                .eq(RechargeOrder::getStatus, RechargeOrderStatus.SUCCESS.getCode()));

        QueryWrapper<CryptoRecharge> usdtRechargeSumWrapper = new QueryWrapper<>();
        usdtRechargeSumWrapper.select("IFNULL(SUM(amount), 0) AS total")
                .ge("created_at", start)
                .lt("created_at", end)
                .eq("status", CryptoRechargeStatus.CREDITED.getCode());
        BigDecimal todayUsdtRechargeAmount = extractSum(cryptoRechargeMapper.selectMaps(usdtRechargeSumWrapper));
        Long todayUsdtRechargeCount = cryptoRechargeMapper.selectCount(new LambdaQueryWrapper<CryptoRecharge>()
                .ge(CryptoRecharge::getCreatedAt, start)
                .lt(CryptoRecharge::getCreatedAt, end)
                .eq(CryptoRecharge::getStatus, CryptoRechargeStatus.CREDITED.getCode()));

        QueryWrapper<CryptoWithdraw> usdtWithdrawSumWrapper = new QueryWrapper<>();
        usdtWithdrawSumWrapper.select("IFNULL(SUM(amount), 0) AS total")
                .ge("created_at", start)
                .lt("created_at", end)
                .eq("status", CryptoWithdrawStatus.SUCCESS.getCode());
        BigDecimal todayUsdtWithdrawAmount = extractSum(cryptoWithdrawMapper.selectMaps(usdtWithdrawSumWrapper));
        Long todayUsdtWithdrawCount = cryptoWithdrawMapper.selectCount(new LambdaQueryWrapper<CryptoWithdraw>()
                .ge(CryptoWithdraw::getCreatedAt, start)
                .lt(CryptoWithdraw::getCreatedAt, end));
        Long pendingWithdrawAuditCount = cryptoWithdrawMapper.selectCount(new LambdaQueryWrapper<CryptoWithdraw>()
                .eq(CryptoWithdraw::getStatus, CryptoWithdrawStatus.PENDING_AUDIT.getCode()));

        QueryWrapper<BetOrder> sportsSumWrapper = new QueryWrapper<>();
        sportsSumWrapper.select("IFNULL(SUM(total_stake), 0) AS total")
                .ge("created_at", start)
                .lt("created_at", end);
        BigDecimal todaySportsBetAmount = extractSum(betOrderMapper.selectMaps(sportsSumWrapper));
        Long todaySportsBetCount = betOrderMapper.selectCount(new LambdaQueryWrapper<BetOrder>()
                .ge(BetOrder::getCreatedAt, start)
                .lt(BetOrder::getCreatedAt, end));

        QueryWrapper<CasinoBetOrder> casinoSumWrapper = new QueryWrapper<>();
        casinoSumWrapper.select("IFNULL(SUM(total_stake), 0) AS total")
                .ge("created_at", start)
                .lt("created_at", end);
        BigDecimal todayCasinoBetAmount = extractSum(casinoBetOrderMapper.selectMaps(casinoSumWrapper));
        Long todayCasinoBetCount = casinoBetOrderMapper.selectCount(new LambdaQueryWrapper<CasinoBetOrder>()
                .ge(CasinoBetOrder::getCreatedAt, start)
                .lt(CasinoBetOrder::getCreatedAt, end));

        QueryWrapper<SlotSpinRecord> slotSumWrapper = new QueryWrapper<>();
        slotSumWrapper.select("IFNULL(SUM(bet_amount), 0) AS total")
                .ge("created_at", start)
                .lt("created_at", end);
        BigDecimal todaySlotBetAmount = extractSum(slotSpinRecordMapper.selectMaps(slotSumWrapper));
        Long todaySlotBetCount = slotSpinRecordMapper.selectCount(new LambdaQueryWrapper<SlotSpinRecord>()
                .ge(SlotSpinRecord::getCreatedAt, start)
                .lt(SlotSpinRecord::getCreatedAt, end));

        QueryWrapper<LotteryOrder> lotterySumWrapper = new QueryWrapper<>();
        lotterySumWrapper.select("IFNULL(SUM(amount), 0) AS total")
                .ge("created_at", start)
                .lt("created_at", end);
        BigDecimal todayLotteryBetAmount = extractSum(lotteryOrderMapper.selectMaps(lotterySumWrapper));
        Long todayLotteryBetCount = lotteryOrderMapper.selectCount(new LambdaQueryWrapper<LotteryOrder>()
                .ge(LotteryOrder::getCreatedAt, start)
                .lt(LotteryOrder::getCreatedAt, end));

        BigDecimal todayTotalBetAmount = todaySportsBetAmount
                .add(todayCasinoBetAmount)
                .add(todaySlotBetAmount)
                .add(todayLotteryBetAmount);
        long todayTotalBetCount = todaySportsBetCount + todayCasinoBetCount
                + todaySlotBetCount + todayLotteryBetCount;

        List<AdminOrderSummaryVO> recentFiatRecharges = rechargeOrderMapper.selectList(
                        new LambdaQueryWrapper<RechargeOrder>().orderByDesc(RechargeOrder::getCreatedAt).last("LIMIT 5"))
                .stream()
                .map(order -> AdminOrderSummaryVO.builder()
                        .orderNo(order.getOrderNo())
                        .userId(order.getUserId())
                        .bizType("FIAT_RECHARGE")
                        .amount(order.getAmount())
                        .winAmount(order.getActualAmount())
                        .status(order.getStatus())
                        .statusDesc(resolveRechargeStatusDesc(order.getStatus()))
                        .createdAt(order.getCreatedAt())
                        .build())
                .collect(Collectors.toList());

        List<AdminOrderSummaryVO> recentWithdraws = cryptoWithdrawMapper.selectList(
                        new LambdaQueryWrapper<CryptoWithdraw>().orderByDesc(CryptoWithdraw::getCreatedAt).last("LIMIT 5"))
                .stream()
                .map(item -> AdminOrderSummaryVO.builder()
                        .orderNo(item.getWithdrawNo())
                        .userId(item.getUserId())
                        .bizType("CRYPTO_WITHDRAW")
                        .amount(item.getAmount())
                        .status(item.getStatus())
                        .statusDesc(CryptoWithdrawStatus.fromCode(item.getStatus()).getDesc())
                        .extraInfo(item.getTxHash())
                        .createdAt(item.getCreatedAt())
                        .build())
                .collect(Collectors.toList());

        return AdminDashboardVO.builder()
                .statDate(LocalDate.now().toString())
                .todayNewUsers(todayNewUsers)
                .totalUsers(totalUsers)
                .frozenUserCount(frozenUserCount)
                .todayFiatRechargeAmount(todayFiatRechargeAmount)
                .todayFiatRechargeCount(todayFiatRechargeCount)
                .todayUsdtRechargeAmount(todayUsdtRechargeAmount)
                .todayUsdtRechargeCount(todayUsdtRechargeCount)
                .todayUsdtWithdrawAmount(todayUsdtWithdrawAmount)
                .todayUsdtWithdrawCount(todayUsdtWithdrawCount)
                .pendingWithdrawAuditCount(pendingWithdrawAuditCount)
                .todaySportsBetAmount(todaySportsBetAmount)
                .todaySportsBetCount(todaySportsBetCount)
                .todayCasinoBetAmount(todayCasinoBetAmount)
                .todayCasinoBetCount(todayCasinoBetCount)
                .todaySlotBetAmount(todaySlotBetAmount)
                .todaySlotBetCount(todaySlotBetCount)
                .todayLotteryBetAmount(todayLotteryBetAmount)
                .todayLotteryBetCount(todayLotteryBetCount)
                .todayTotalBetAmount(todayTotalBetAmount)
                .todayTotalBetCount(todayTotalBetCount)
                .recentFiatRecharges(recentFiatRecharges)
                .recentWithdraws(recentWithdraws)
                .build();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AdminActionResultVO manualAdjust(AdminWalletAdjustDTO request, Long operatorId) {
        AccountType accountType;
        try {
            accountType = AccountType.valueOf(request.getAccountType().toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new BizException(ResultCodeEnum.PARAM_ERROR, "账户类型无效");
        }
        String direction = request.getDirection().toUpperCase();
        if (!"IN".equals(direction) && !"OUT".equals(direction)) {
            throw new BizException(ResultCodeEnum.PARAM_ERROR, "调账方向必须为 IN 或 OUT");
        }

        String orderNo = "ADJ" + snowflakeIdGenerator.nextId();
        LedgerCommand command = new LedgerCommand();
        command.setIdempotentKey("ADMIN-ADJ-" + orderNo);
        command.setUserId(request.getUserId());
        command.setAccountType(accountType);
        command.setCurrency(StringUtils.hasText(request.getCurrency()) ? request.getCurrency() : "CNY");
        command.setChainType(request.getChainType());
        command.setBizType(LedgerBizType.MANUAL_ADJUST);
        command.setBizOrderNo(orderNo);
        command.setAmount(request.getAmount());
        command.setRemark(request.getReason());
        command.setOperatorId(operatorId);

        if ("IN".equals(direction)) {
            ledgerService.recharge(command);
        } else {
            ledgerService.withdraw(command);
        }
        try {
            recordOperationLog(operatorId, "WALLET", "ADJUST", "USER",
                    String.valueOf(request.getUserId()),
                    OBJECT_MAPPER.writeValueAsString(Map.of(
                            "userId", request.getUserId(),
                            "amount", request.getAmount(),
                            "direction", direction,
                            "reason", request.getReason() != null ? request.getReason() : ""
                    )));
        } catch (Exception ignored) {
            recordOperationLog(operatorId, "WALLET", "ADJUST", "USER",
                    String.valueOf(request.getUserId()), request.getReason());
        }
        return AdminActionResultVO.builder().success(true).message("人工调账成功").build();
    }

    @Override
    public PageResult<AdminWalletFreezeVO> listFreezeRecords(AdminFreezeQueryDTO query) {
        LambdaQueryWrapper<WalletFreezeRecord> wrapper = buildFreezeWrapper(query);
        wrapper.eq(WalletFreezeRecord::getStatus, FreezeStatus.FROZEN.getCode());
        return pageFreezeRecords(query, wrapper);
    }

    @Override
    public PageResult<AdminWalletFreezeVO> listUnfreezeRecords(AdminFreezeQueryDTO query) {
        LambdaQueryWrapper<WalletFreezeRecord> wrapper = buildFreezeWrapper(query);
        if (query.getStatus() != null) {
            wrapper.eq(WalletFreezeRecord::getStatus, query.getStatus());
        } else {
            wrapper.in(WalletFreezeRecord::getStatus,
                    FreezeStatus.UNFROZEN.getCode(), FreezeStatus.DEBITED.getCode());
        }
        return pageFreezeRecords(query, wrapper);
    }

    @Override
    public PageResult<AdminWalletAuditVO> listWalletAudit(AdminWalletQueryDTO query) {
        LambdaQueryWrapper<WalletAccount> wrapper = new LambdaQueryWrapper<>();
        if (query.getUserId() != null) {
            wrapper.eq(WalletAccount::getUserId, query.getUserId());
        }
        if (StringUtils.hasText(query.getAccountType())) {
            wrapper.eq(WalletAccount::getAccountType, query.getAccountType());
        }
        wrapper.orderByDesc(WalletAccount::getUpdatedAt);
        Page<WalletAccount> page = walletAccountMapper.selectPage(
                new Page<>(query.getPageNum(), query.getPageSize()), wrapper);
        List<AdminWalletAuditVO> records = page.getRecords().stream()
                .map(this::buildWalletAudit)
                .collect(Collectors.toList());
        return PageResult.of(page.getTotal(), records);
    }

    @Override
    public PageResult<AdminFundOverviewVO> listFundOverview(AdminFundOverviewQueryDTO query) {
        Set<Long> targetUserIds = null;
        if (StringUtils.hasText(query.getUsername())) {
            List<User> users = userMapper.selectList(new LambdaQueryWrapper<User>()
                    .like(User::getUsername, query.getUsername().trim()));
            targetUserIds = users.stream().map(User::getId).collect(Collectors.toSet());
            if (targetUserIds.isEmpty()) {
                return PageResult.of(0L, List.of());
            }
        }

        QueryWrapper<WalletAccount> countWrapper = new QueryWrapper<>();
        if (query.getUserId() != null) {
            countWrapper.eq("user_id", query.getUserId());
        }
        if (targetUserIds != null) {
            countWrapper.in("user_id", targetUserIds);
        }
        countWrapper.select("COUNT(DISTINCT user_id) AS cnt");
        List<Map<String, Object>> countRows = walletAccountMapper.selectMaps(countWrapper);
        long total = countRows.isEmpty() || countRows.get(0).get("cnt") == null
                ? 0L
                : ((Number) countRows.get(0).get("cnt")).longValue();
        if (total == 0L) {
            return PageResult.of(0L, List.of());
        }

        int offset = Math.max(0, (query.getPageNum() - 1) * query.getPageSize());
        QueryWrapper<WalletAccount> groupWrapper = new QueryWrapper<>();
        if (query.getUserId() != null) {
            groupWrapper.eq("user_id", query.getUserId());
        }
        if (targetUserIds != null) {
            groupWrapper.in("user_id", targetUserIds);
        }
        groupWrapper.select("user_id",
                        "SUM(available_balance) AS available_balance",
                        "SUM(frozen_balance) AS frozen_balance")
                .groupBy("user_id")
                .orderByDesc("user_id")
                .last("LIMIT " + offset + "," + query.getPageSize());
        List<Map<String, Object>> rows = walletAccountMapper.selectMaps(groupWrapper);
        Set<Long> userIds = rows.stream()
                .map(row -> ((Number) row.get("user_id")).longValue())
                .collect(Collectors.toSet());
        Map<Long, User> userMap = userIds.isEmpty()
                ? Map.of()
                : userMapper.selectBatchIds(userIds).stream()
                .collect(Collectors.toMap(User::getId, user -> user, (a, b) -> a));

        List<AdminFundOverviewVO> records = rows.stream().map(row -> {
            Long userId = ((Number) row.get("user_id")).longValue();
            BigDecimal available = toBigDecimal(row.get("available_balance"));
            BigDecimal frozen = toBigDecimal(row.get("frozen_balance"));
            User user = userMap.get(userId);
            return AdminFundOverviewVO.builder()
                    .userId(userId)
                    .username(user != null ? user.getUsername() : null)
                    .availableBalance(available)
                    .frozenBalance(frozen)
                    .totalAssets(available.add(frozen))
                    .build();
        }).collect(Collectors.toList());
        return PageResult.of(total, records);
    }

    @Override
    public PageResult<LedgerVO> listFundAuditLedgers(AdminLedgerQueryDTO query) {
        if (StringUtils.hasText(query.getBizCategory()) && !StringUtils.hasText(query.getBizType())) {
            List<String> bizTypes = FUND_BIZ_CATEGORIES.get(query.getBizCategory().trim().toUpperCase());
            if (bizTypes == null || bizTypes.isEmpty()) {
                throw new BizException(ResultCodeEnum.PARAM_ERROR, "不支持的账变分类: " + query.getBizCategory());
            }
            LambdaQueryWrapper<WalletLedger> wrapper = new LambdaQueryWrapper<>();
            if (query.getUserId() != null) {
                wrapper.eq(WalletLedger::getUserId, query.getUserId());
            }
            wrapper.in(WalletLedger::getBizType, bizTypes);
            if (StringUtils.hasText(query.getBizOrderNo())) {
                wrapper.eq(WalletLedger::getBizOrderNo, query.getBizOrderNo().trim());
            }
            if (query.getStartTime() != null) {
                wrapper.ge(WalletLedger::getCreatedAt, query.getStartTime());
            }
            if (query.getEndTime() != null) {
                wrapper.le(WalletLedger::getCreatedAt, query.getEndTime());
            }
            wrapper.orderByDesc(WalletLedger::getCreatedAt);
            Page<WalletLedger> page = walletLedgerMapper.selectPage(
                    new Page<>(query.getPageNum(), query.getPageSize()), wrapper);
            List<LedgerVO> records = page.getRecords().stream().map(this::toLedgerVO).collect(Collectors.toList());
            return PageResult.of(page.getTotal(), records);
        }
        return listLedgers(query);
    }

    @Override
    public AdminFundChainTraceVO traceFundChain(String orderNo) {
        if (!StringUtils.hasText(orderNo)) {
            throw new BizException(ResultCodeEnum.PARAM_ERROR, "订单号不能为空");
        }
        String normalizedOrderNo = orderNo.trim();
        List<WalletLedger> ledgers = walletLedgerMapper.selectList(new LambdaQueryWrapper<WalletLedger>()
                .eq(WalletLedger::getBizOrderNo, normalizedOrderNo)
                .orderByAsc(WalletLedger::getCreatedAt));
        OrderTraceContext traceContext = resolveOrderTraceContext(normalizedOrderNo);
        Long userId = traceContext.userId();
        if (userId == null && !ledgers.isEmpty()) {
            userId = ledgers.get(0).getUserId();
        }
        if (userId == null && traceContext.orderDetail().isEmpty() && ledgers.isEmpty()) {
            throw new BizException(ResultCodeEnum.ORDER_NOT_FOUND, "未找到与该订单号关联的资金记录");
        }
        List<LedgerVO> ledgerRecords = ledgers.stream().map(this::toLedgerVO).collect(Collectors.toList());
        return AdminFundChainTraceVO.builder()
                .orderNo(normalizedOrderNo)
                .orderType(traceContext.orderType())
                .orderTypeDesc(traceContext.orderTypeDesc())
                .userId(userId)
                .orderDetail(traceContext.orderDetail())
                .ledgers(ledgerRecords)
                .build();
    }

    @Override
    public PageResult<AdminWalletAuditVO> listFundReconcile(AdminFundReconcileQueryDTO query) {
        if (query.getConsistent() == null) {
            LambdaQueryWrapper<WalletAccount> wrapper = buildWalletAccountWrapper(query);
            Page<WalletAccount> page = walletAccountMapper.selectPage(
                    new Page<>(query.getPageNum(), query.getPageSize()), wrapper);
            List<AdminWalletAuditVO> records = page.getRecords().stream()
                    .map(this::buildWalletAudit)
                    .collect(Collectors.toList());
            return PageResult.of(page.getTotal(), records);
        }

        LambdaQueryWrapper<WalletAccount> wrapper = buildWalletAccountWrapper(query);
        List<AdminWalletAuditVO> filtered = walletAccountMapper.selectList(wrapper).stream()
                .map(this::buildWalletAudit)
                .filter(vo -> query.getConsistent().equals(vo.getConsistent()))
                .collect(Collectors.toList());
        int fromIndex = Math.max(0, (query.getPageNum() - 1) * query.getPageSize());
        int toIndex = Math.min(fromIndex + query.getPageSize(), filtered.size());
        List<AdminWalletAuditVO> pageRecords = fromIndex >= filtered.size()
                ? List.of()
                : filtered.subList(fromIndex, toIndex);
        return PageResult.of((long) filtered.size(), pageRecords);
    }

    @Override
    public byte[] exportFundAudit(String exportType, String format, AdminLedgerQueryDTO ledgerQuery,
                                  AdminFundOverviewQueryDTO overviewQuery,
                                  AdminFundReconcileQueryDTO reconcileQuery) {
        String normalizedType = exportType == null ? "" : exportType.trim().toUpperCase();
        StringBuilder csv = new StringBuilder('\ufeff');
        switch (normalizedType) {
            case "OVERVIEW" -> appendFundOverviewCsv(csv, overviewQuery != null ? overviewQuery : new AdminFundOverviewQueryDTO());
            case "LEDGER" -> appendFundLedgerCsv(csv, ledgerQuery != null ? ledgerQuery : new AdminLedgerQueryDTO());
            case "RECONCILE" -> appendFundReconcileCsv(csv, reconcileQuery != null ? reconcileQuery : new AdminFundReconcileQueryDTO());
            default -> throw new BizException(ResultCodeEnum.PARAM_ERROR, "不支持的导出类型: " + exportType);
        }
        return csv.toString().getBytes(StandardCharsets.UTF_8);
    }

    @Override
    public String resolveFundAuditExportFilename(String exportType, String format) {
        String type = exportType == null ? "fund" : exportType.trim().toLowerCase();
        String ext = "excel".equalsIgnoreCase(format) ? "csv" : "csv";
        return "fund_audit_" + type + "." + ext;
    }

    @Override
    public List<AdminPaymentChannelVO> listAdminPaymentChannels() {
        return paymentChannelMapper.selectList(new LambdaQueryWrapper<PaymentChannel>()
                        .orderByAsc(PaymentChannel::getId))
                .stream()
                .map(this::toAdminPaymentChannelVO)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AdminActionResultVO saveAdminPaymentChannel(AdminPaymentChannelSaveDTO request) {
        PaymentChannel existing = paymentChannelMapper.selectOne(new LambdaQueryWrapper<PaymentChannel>()
                .eq(PaymentChannel::getChannelCode, request.getChannelCode())
                .ne(request.getChannelId() != null, PaymentChannel::getId, request.getChannelId())
                .last("LIMIT 1"));
        if (existing != null) {
            throw new BizException(ResultCodeEnum.PARAM_ERROR, "渠道编码已存在");
        }
        LocalDateTime now = LocalDateTime.now();
        PaymentChannel channel;
        if (request.getChannelId() != null) {
            channel = paymentChannelMapper.selectById(request.getChannelId());
            if (channel == null) {
                throw new BizException(ResultCodeEnum.PARAM_ERROR, "支付渠道不存在");
            }
        } else {
            channel = new PaymentChannel();
            channel.setId(snowflakeIdGenerator.nextId());
            channel.setCreatedAt(now);
        }
        channel.setChannelCode(request.getChannelCode());
        channel.setChannelName(request.getChannelName());
        channel.setChannelType(request.getChannelType());
        channel.setDirection(request.getDirection());
        channel.setMerchantId(request.getMerchantId());
        if (StringUtils.hasText(request.getApiKey())) {
            channel.setApiKey(request.getApiKey());
        }
        channel.setCallbackUrl(request.getCallbackUrl());
        channel.setSettlementType(request.getSettlementType());
        channel.setFeeRate(request.getFeeRate() != null ? request.getFeeRate() : BigDecimal.ZERO);
        channel.setMinAmount(request.getMinAmount());
        channel.setMaxAmount(request.getMaxAmount());
        channel.setStatus(request.getStatus());
        channel.setConfigJson(request.getConfigJson());
        channel.setUpdatedAt(now);
        if (request.getChannelId() != null) {
            paymentChannelMapper.updateById(channel);
        } else {
            paymentChannelMapper.insert(channel);
        }
        return AdminActionResultVO.builder()
                .success(true)
                .message(request.getChannelId() != null ? "支付渠道已更新" : "支付渠道已创建")
                .build();
    }

    @Override
    public AdminSystemConfigVO getAdminSystemConfig(String configKey) {
        String normalizedKey = normalizeConfigKey(configKey);
        SystemConfig stored = systemConfigMapper.selectOne(new LambdaQueryWrapper<SystemConfig>()
                .eq(SystemConfig::getConfigKey, normalizedKey)
                .last("LIMIT 1"));
        if (stored != null) {
            return AdminSystemConfigVO.builder()
                    .configKey(stored.getConfigKey())
                    .description(stored.getDescription())
                    .configJson(stored.getConfigValue())
                    .fromDatabase(true)
                    .updatedAt(stored.getUpdatedAt())
                    .build();
        }
        return AdminSystemConfigVO.builder()
                .configKey(normalizedKey)
                .description(defaultConfigDescription(normalizedKey))
                .configJson(defaultConfigJson(normalizedKey))
                .fromDatabase(false)
                .build();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AdminActionResultVO saveAdminSystemConfig(AdminSystemConfigSaveDTO request) {
        validateConfigJson(request.getConfigJson());
        String normalizedKey = normalizeConfigKey(request.getConfigKey());
        SystemConfig stored = systemConfigMapper.selectOne(new LambdaQueryWrapper<SystemConfig>()
                .eq(SystemConfig::getConfigKey, normalizedKey)
                .last("LIMIT 1"));
        LocalDateTime now = LocalDateTime.now();
        if (stored == null) {
            stored = new SystemConfig();
            stored.setId(snowflakeIdGenerator.nextId());
            stored.setConfigKey(normalizedKey);
            stored.setConfigValue(request.getConfigJson().trim());
            stored.setDescription(StringUtils.hasText(request.getDescription())
                    ? request.getDescription()
                    : defaultConfigDescription(normalizedKey));
            stored.setUpdatedAt(now);
            systemConfigMapper.insert(stored);
        } else {
            stored.setConfigValue(request.getConfigJson().trim());
            stored.setDescription(StringUtils.hasText(request.getDescription())
                    ? request.getDescription()
                    : defaultConfigDescription(normalizedKey));
            stored.setUpdatedAt(now);
            systemConfigMapper.updateById(stored);
        }
        return AdminActionResultVO.builder().success(true).message("系统配置已保存").build();
    }

    private AdminRiskUserVO buildRiskUser(User user, AdminRiskQueryDTO query) {
        List<String> tags = new ArrayList<>();
        LoginLog latest = loginLogMapper.selectOne(new LambdaQueryWrapper<LoginLog>()
                .eq(LoginLog::getUserId, user.getId())
                .orderByDesc(LoginLog::getLoginAt)
                .last("LIMIT 1"));
        String ip = latest != null ? latest.getLoginIp() : null;
        String device = latest != null ? latest.getDeviceType() : null;
        if (StringUtils.hasText(ip)) {
            Long ipCount = loginLogMapper.selectCount(new LambdaQueryWrapper<LoginLog>()
                    .eq(LoginLog::getLoginIp, ip)
                    .ne(LoginLog::getUserId, user.getId()));
            if (ipCount != null && ipCount > 2) {
                tags.add("重复IP");
            }
        }
        if (StringUtils.hasText(device)) {
            Long deviceCount = loginLogMapper.selectCount(new LambdaQueryWrapper<LoginLog>()
                    .eq(LoginLog::getDeviceType, device)
                    .ne(LoginLog::getUserId, user.getId()));
            if (deviceCount != null && deviceCount > 2) {
                tags.add("重复设备");
            }
        }
        Long betCount = betOrderMapper.selectCount(new LambdaQueryWrapper<BetOrder>()
                .eq(BetOrder::getUserId, user.getId())
                .ge(BetOrder::getCreatedAt, LocalDateTime.now().minusHours(24)));
        if (betCount != null && betCount > 50) {
            tags.add("异常投注");
        }
        Long withdrawCount = cryptoWithdrawMapper.selectCount(new LambdaQueryWrapper<CryptoWithdraw>()
                .eq(CryptoWithdraw::getUserId, user.getId())
                .ge(CryptoWithdraw::getCreatedAt, LocalDateTime.now().minusHours(24)));
        if (withdrawCount != null && withdrawCount > 5) {
            tags.add("频繁提现");
        }
        if (query.getLoginIp() != null && !query.getLoginIp().equals(ip)) {
            tags.clear();
        }
        return AdminRiskUserVO.builder()
                .userId(user.getId())
                .username(user.getUsername())
                .status(user.getStatus())
                .riskTags(tags)
                .lastLoginIp(ip)
                .deviceType(device)
                .recentBetCount(betCount)
                .recentWithdrawCount(withdrawCount)
                .build();
    }

    private User requireUser(Long userId) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new BizException(ResultCodeEnum.USER_NOT_FOUND);
        }
        return user;
    }

    private AdminUserVO toUserVO(User user) {
        return AdminUserVO.builder()
                .userId(user.getId())
                .username(user.getUsername())
                .phone(user.getPhone())
                .inviteCode(user.getInviteCode())
                .agentId(user.getAgentId())
                .status(user.getStatus())
                .statusDesc(resolveUserStatusDesc(user.getStatus()))
                .kycStatus(user.getKycStatus())
                .registerTime(user.getCreatedAt())
                .lastLoginAt(user.getLastLoginAt())
                .build();
    }

    private AdminWalletVO toWalletVO(WalletAccount account) {
        return AdminWalletVO.builder()
                .userId(account.getUserId())
                .accountType(account.getAccountType())
                .currency(account.getCurrency())
                .chainType(account.getChainType())
                .availableBalance(account.getAvailableBalance())
                .frozenBalance(account.getFrozenBalance())
                .status(account.getStatus())
                .build();
    }

    private AdminCallbackLogVO toCallbackLogVO(PaymentCallbackLog log) {
        return AdminCallbackLogVO.builder()
                .callbackId(log.getCallbackId())
                .signValid(log.getSignValid())
                .processStatus(log.getProcessStatus())
                .errorMsg(log.getErrorMsg())
                .parsedAmount(log.getParsedAmount())
                .createdAt(log.getCreatedAt())
                .build();
    }

    private String resolveUserStatusDesc(Integer status) {
        if (status == null) {
            return "未知";
        }
        for (UserStatus item : UserStatus.values()) {
            if (item.getCode() == status) {
                return item.getDesc();
            }
        }
        return "未知";
    }

    private LambdaQueryWrapper<User> buildUserWrapper(AdminUserQueryDTO query) {
        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(query.getUsername())) {
            wrapper.like(User::getUsername, query.getUsername());
        }
        if (query.getUserId() != null) {
            wrapper.eq(User::getId, query.getUserId());
        }
        if (StringUtils.hasText(query.getPhone())) {
            wrapper.eq(User::getPhone, query.getPhone());
        }
        if (StringUtils.hasText(query.getInviteCode())) {
            wrapper.eq(User::getInviteCode, query.getInviteCode());
        }
        if (query.getStatus() != null) {
            wrapper.eq(User::getStatus, query.getStatus());
        }
        if (query.getRegisterStart() != null) {
            wrapper.ge(User::getCreatedAt, query.getRegisterStart());
        }
        if (query.getRegisterEnd() != null) {
            wrapper.le(User::getCreatedAt, query.getRegisterEnd());
        }
        wrapper.orderByDesc(User::getCreatedAt);
        return wrapper;
    }

    private LambdaQueryWrapper<RechargeOrder> buildOrderWrapper(AdminOrderQueryDTO query) {
        LambdaQueryWrapper<RechargeOrder> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(query.getOrderNo())) {
            wrapper.eq(RechargeOrder::getOrderNo, query.getOrderNo());
        }
        if (query.getUserId() != null) {
            wrapper.eq(RechargeOrder::getUserId, query.getUserId());
        }
        if (query.getStatus() != null) {
            wrapper.eq(RechargeOrder::getStatus, query.getStatus());
        }
        if (query.getStartTime() != null) {
            wrapper.ge(RechargeOrder::getCreatedAt, query.getStartTime());
        }
        if (query.getEndTime() != null) {
            wrapper.le(RechargeOrder::getCreatedAt, query.getEndTime());
        }
        wrapper.orderByDesc(RechargeOrder::getCreatedAt);
        return wrapper;
    }

    private LambdaQueryWrapper<BetOrder> buildBetOrderWrapper(AdminOrderQueryDTO query) {
        LambdaQueryWrapper<BetOrder> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(query.getOrderNo())) {
            wrapper.eq(BetOrder::getOrderNo, query.getOrderNo());
        }
        if (query.getUserId() != null) {
            wrapper.eq(BetOrder::getUserId, query.getUserId());
        }
        if (query.getStatus() != null) {
            wrapper.eq(BetOrder::getStatus, query.getStatus());
        }
        wrapper.orderByDesc(BetOrder::getCreatedAt);
        return wrapper;
    }

    private <T> void applyCommonOrderFilter(LambdaQueryWrapper<T> wrapper, AdminOrderQueryDTO query,
                                            com.baomidou.mybatisplus.core.toolkit.support.SFunction<T, Long> userIdCol,
                                            com.baomidou.mybatisplus.core.toolkit.support.SFunction<T, String> orderNoCol,
                                            com.baomidou.mybatisplus.core.toolkit.support.SFunction<T, Integer> statusCol,
                                            com.baomidou.mybatisplus.core.toolkit.support.SFunction<T, LocalDateTime> createdCol) {
        if (query.getUserId() != null) {
            wrapper.eq(userIdCol, query.getUserId());
        }
        if (StringUtils.hasText(query.getOrderNo())) {
            wrapper.eq(orderNoCol, query.getOrderNo());
        }
        if (query.getStatus() != null) {
            wrapper.eq(statusCol, query.getStatus());
        }
        wrapper.orderByDesc(createdCol);
    }

    private LocalDateTime startOfToday() {
        return LocalDate.now().atStartOfDay();
    }

    private LocalDateTime startOfTomorrow() {
        return LocalDate.now().plusDays(1).atStartOfDay();
    }

    private BigDecimal extractSum(List<Map<String, Object>> maps) {
        if (maps == null || maps.isEmpty() || maps.get(0) == null) {
            return BigDecimal.ZERO;
        }
        Object value = maps.get(0).get("total");
        if (value == null) {
            return BigDecimal.ZERO;
        }
        if (value instanceof BigDecimal decimal) {
            return decimal;
        }
        return new BigDecimal(value.toString());
    }

    private String resolveRechargeStatusDesc(Integer status) {
        if (status == null) {
            return "未知";
        }
        return RechargeOrderStatus.fromCode(status).getDesc();
    }

    private LambdaQueryWrapper<WalletFreezeRecord> buildFreezeWrapper(AdminFreezeQueryDTO query) {
        LambdaQueryWrapper<WalletFreezeRecord> wrapper = new LambdaQueryWrapper<>();
        if (query.getUserId() != null) {
            wrapper.eq(WalletFreezeRecord::getUserId, query.getUserId());
        }
        if (StringUtils.hasText(query.getBizType())) {
            wrapper.eq(WalletFreezeRecord::getBizType, query.getBizType());
        }
        if (StringUtils.hasText(query.getBizOrderNo())) {
            wrapper.eq(WalletFreezeRecord::getBizOrderNo, query.getBizOrderNo());
        }
        if (query.getStartTime() != null) {
            wrapper.ge(WalletFreezeRecord::getCreatedAt, query.getStartTime());
        }
        if (query.getEndTime() != null) {
            wrapper.le(WalletFreezeRecord::getCreatedAt, query.getEndTime());
        }
        wrapper.orderByDesc(WalletFreezeRecord::getCreatedAt);
        return wrapper;
    }

    private PageResult<AdminWalletFreezeVO> pageFreezeRecords(AdminFreezeQueryDTO query,
                                                              LambdaQueryWrapper<WalletFreezeRecord> wrapper) {
        Page<WalletFreezeRecord> page = walletFreezeRecordMapper.selectPage(
                new Page<>(query.getPageNum(), query.getPageSize()), wrapper);
        List<AdminWalletFreezeVO> records = page.getRecords().stream()
                .map(this::toFreezeVO)
                .collect(Collectors.toList());
        return PageResult.of(page.getTotal(), records);
    }

    private AdminWalletFreezeVO toFreezeVO(WalletFreezeRecord record) {
        return AdminWalletFreezeVO.builder()
                .freezeNo(record.getFreezeNo())
                .userId(record.getUserId())
                .accountId(record.getAccountId())
                .bizType(record.getBizType())
                .bizOrderNo(record.getBizOrderNo())
                .amount(record.getAmount())
                .status(record.getStatus())
                .statusDesc(resolveFreezeStatusDesc(record.getStatus()))
                .ledgerId(record.getLedgerId())
                .unfreezeLedgerId(record.getUnfreezeLedgerId())
                .createdAt(record.getCreatedAt())
                .updatedAt(record.getUpdatedAt())
                .build();
    }

    private String resolveFreezeStatusDesc(Integer status) {
        if (status == null) {
            return "未知";
        }
        if (status == FreezeStatus.FROZEN.getCode()) {
            return "冻结中";
        }
        if (status == FreezeStatus.UNFROZEN.getCode()) {
            return "已解冻";
        }
        if (status == FreezeStatus.DEBITED.getCode()) {
            return "已扣款";
        }
        return String.valueOf(status);
    }

    private AdminWalletAuditVO buildWalletAudit(WalletAccount account) {
        WalletLedger latest = walletLedgerMapper.selectOne(new LambdaQueryWrapper<WalletLedger>()
                .eq(WalletLedger::getAccountId, account.getId())
                .orderByDesc(WalletLedger::getCreatedAt)
                .last("LIMIT 1"));

        BigDecimal ledgerAvailable = latest != null ? latest.getAfterAvailable() : BigDecimal.ZERO;
        BigDecimal ledgerFrozen = latest != null ? latest.getAfterFrozen() : BigDecimal.ZERO;
        boolean hasLedger = latest != null;
        boolean consistent = hasLedger
                && account.getAvailableBalance().compareTo(ledgerAvailable) == 0
                && account.getFrozenBalance().compareTo(ledgerFrozen) == 0;
        if (!hasLedger && account.getAvailableBalance().signum() == 0
                && account.getFrozenBalance().signum() == 0) {
            consistent = true;
        }

        String remark;
        if (!hasLedger) {
            remark = account.getAvailableBalance().signum() == 0 && account.getFrozenBalance().signum() == 0
                    ? "无账变记录，余额为零"
                    : "无账变记录但账户有余额";
        } else if (consistent) {
            remark = "账实一致";
        } else {
            remark = "账实不一致";
        }

        BigDecimal diffAvailable = account.getAvailableBalance().subtract(ledgerAvailable);
        BigDecimal diffFrozen = account.getFrozenBalance().subtract(ledgerFrozen);
        BigDecimal diffAmount = diffAvailable.abs().add(diffFrozen.abs());

        return AdminWalletAuditVO.builder()
                .userId(account.getUserId())
                .accountId(account.getId())
                .accountType(account.getAccountType())
                .currency(account.getCurrency())
                .chainType(account.getChainType())
                .availableBalance(account.getAvailableBalance())
                .frozenBalance(account.getFrozenBalance())
                .ledgerAvailableBalance(ledgerAvailable)
                .ledgerFrozenBalance(ledgerFrozen)
                .diffAvailableAmount(diffAvailable)
                .diffFrozenAmount(diffFrozen)
                .diffAmount(diffAmount)
                .consistent(consistent)
                .remark(remark)
                .build();
    }

    private LambdaQueryWrapper<WalletAccount> buildWalletAccountWrapper(AdminWalletQueryDTO query) {
        LambdaQueryWrapper<WalletAccount> wrapper = new LambdaQueryWrapper<>();
        if (query.getUserId() != null) {
            wrapper.eq(WalletAccount::getUserId, query.getUserId());
        }
        if (StringUtils.hasText(query.getAccountType())) {
            wrapper.eq(WalletAccount::getAccountType, query.getAccountType());
        }
        wrapper.orderByDesc(WalletAccount::getUpdatedAt);
        return wrapper;
    }

    private LedgerVO toLedgerVO(WalletLedger ledger) {
        return LedgerVO.builder()
                .ledgerNo(ledger.getLedgerNo())
                .accountId(ledger.getAccountId())
                .userId(ledger.getUserId())
                .bizType(ledger.getBizType())
                .bizOrderNo(ledger.getBizOrderNo())
                .direction(ledger.getDirection())
                .amount(ledger.getAmount())
                .beforeAvailable(ledger.getBeforeAvailable())
                .afterAvailable(ledger.getAfterAvailable())
                .beforeFrozen(ledger.getBeforeFrozen())
                .afterFrozen(ledger.getAfterFrozen())
                .remark(ledger.getRemark())
                .createdAt(ledger.getCreatedAt())
                .build();
    }

    private BigDecimal toBigDecimal(Object value) {
        if (value == null) {
            return BigDecimal.ZERO;
        }
        if (value instanceof BigDecimal decimal) {
            return decimal;
        }
        return new BigDecimal(String.valueOf(value));
    }

    private record OrderTraceContext(String orderType, String orderTypeDesc, Long userId,
                                     Map<String, Object> orderDetail) {
    }

    private OrderTraceContext resolveOrderTraceContext(String orderNo) {
        RechargeOrder rechargeOrder = rechargeOrderMapper.selectByOrderNo(orderNo);
        if (rechargeOrder != null) {
            Map<String, Object> detail = new LinkedHashMap<>();
            detail.put("orderNo", rechargeOrder.getOrderNo());
            detail.put("amount", rechargeOrder.getAmount());
            detail.put("status", rechargeOrder.getStatus());
            detail.put("channelId", rechargeOrder.getChannelId());
            detail.put("createdAt", rechargeOrder.getCreatedAt());
            return new OrderTraceContext("RECHARGE", "法币充值", rechargeOrder.getUserId(), detail);
        }

        WithdrawOrder withdrawOrder = withdrawOrderMapper.selectByOrderNo(orderNo);
        if (withdrawOrder != null) {
            Map<String, Object> detail = new LinkedHashMap<>();
            detail.put("orderNo", withdrawOrder.getOrderNo());
            detail.put("amount", withdrawOrder.getAmount());
            detail.put("status", withdrawOrder.getStatus());
            detail.put("createdAt", withdrawOrder.getCreatedAt());
            return new OrderTraceContext("WITHDRAW", "法币提款", withdrawOrder.getUserId(), detail);
        }

        CryptoRecharge cryptoRecharge = cryptoRechargeMapper.selectOne(new LambdaQueryWrapper<CryptoRecharge>()
                .eq(CryptoRecharge::getRechargeNo, orderNo)
                .last("LIMIT 1"));
        if (cryptoRecharge != null) {
            Map<String, Object> detail = new LinkedHashMap<>();
            detail.put("rechargeNo", cryptoRecharge.getRechargeNo());
            detail.put("amount", cryptoRecharge.getAmount());
            detail.put("status", cryptoRecharge.getStatus());
            detail.put("chainType", cryptoRecharge.getChainType());
            detail.put("txHash", cryptoRecharge.getTxHash());
            detail.put("createdAt", cryptoRecharge.getCreatedAt());
            return new OrderTraceContext("USDT_RECHARGE", "USDT充值", cryptoRecharge.getUserId(), detail);
        }

        CryptoWithdraw cryptoWithdraw = cryptoWithdrawMapper.selectByWithdrawNo(orderNo);
        if (cryptoWithdraw != null) {
            Map<String, Object> detail = new LinkedHashMap<>();
            detail.put("withdrawNo", cryptoWithdraw.getWithdrawNo());
            detail.put("amount", cryptoWithdraw.getAmount());
            detail.put("status", cryptoWithdraw.getStatus());
            detail.put("chainType", cryptoWithdraw.getChainType());
            detail.put("createdAt", cryptoWithdraw.getCreatedAt());
            return new OrderTraceContext("USDT_WITHDRAW", "USDT提款", cryptoWithdraw.getUserId(), detail);
        }

        BetOrder betOrder = betOrderMapper.selectByOrderNo(orderNo);
        if (betOrder != null) {
            Map<String, Object> detail = new LinkedHashMap<>();
            detail.put("orderNo", betOrder.getOrderNo());
            detail.put("totalStake", betOrder.getTotalStake());
            detail.put("status", betOrder.getStatus());
            detail.put("createdAt", betOrder.getCreatedAt());
            return new OrderTraceContext("SPORT_BET", "体育投注", betOrder.getUserId(), detail);
        }

        CasinoBetOrder casinoOrder = casinoBetOrderMapper.selectByOrderNo(orderNo);
        if (casinoOrder != null) {
            Map<String, Object> detail = new LinkedHashMap<>();
            detail.put("orderNo", casinoOrder.getOrderNo());
            detail.put("totalStake", casinoOrder.getTotalStake());
            detail.put("winAmount", casinoOrder.getWinAmount());
            detail.put("status", casinoOrder.getStatus());
            detail.put("gameType", casinoOrder.getGameType());
            detail.put("createdAt", casinoOrder.getCreatedAt());
            return new OrderTraceContext("CASINO_BET", "真人投注", casinoOrder.getUserId(), detail);
        }

        LotteryOrder lotteryOrder = lotteryOrderMapper.selectByOrderNo(orderNo);
        if (lotteryOrder != null) {
            Map<String, Object> detail = new LinkedHashMap<>();
            detail.put("orderNo", lotteryOrder.getOrderNo());
            detail.put("amount", lotteryOrder.getAmount());
            detail.put("prizeAmount", lotteryOrder.getPrizeAmount());
            detail.put("status", lotteryOrder.getStatus());
            detail.put("lotteryType", lotteryOrder.getLotteryType());
            detail.put("createdAt", lotteryOrder.getCreatedAt());
            return new OrderTraceContext("LOTTERY_BET", "彩票投注", lotteryOrder.getUserId(), detail);
        }

        SlotSpinRecord slotSpin = slotSpinRecordMapper.selectBySpinNo(orderNo);
        if (slotSpin != null) {
            Map<String, Object> detail = new LinkedHashMap<>();
            detail.put("spinNo", slotSpin.getSpinNo());
            detail.put("betAmount", slotSpin.getBetAmount());
            detail.put("winAmount", slotSpin.getWinAmount());
            detail.put("status", slotSpin.getStatus());
            detail.put("gameId", slotSpin.getGameId());
            detail.put("createdAt", slotSpin.getCreatedAt());
            return new OrderTraceContext("SLOT_SPIN", "老虎机投注", slotSpin.getUserId(), detail);
        }

        RewardRecord rewardRecord = rewardRecordMapper.selectByRewardNo(orderNo);
        if (rewardRecord != null) {
            Map<String, Object> detail = new LinkedHashMap<>();
            detail.put("rewardNo", rewardRecord.getRewardNo());
            detail.put("rewardAmount", rewardRecord.getRewardAmount());
            detail.put("status", rewardRecord.getStatus());
            detail.put("activityId", rewardRecord.getActivityId());
            detail.put("createdAt", rewardRecord.getCreatedAt());
            return new OrderTraceContext("ACTIVITY_REWARD", "活动奖励", rewardRecord.getUserId(), detail);
        }

        CommissionRecord commissionRecord = commissionRecordMapper.selectByCommissionNo(orderNo);
        if (commissionRecord != null) {
            Map<String, Object> detail = new LinkedHashMap<>();
            detail.put("commissionNo", commissionRecord.getCommissionNo());
            detail.put("commissionAmount", commissionRecord.getCommissionAmount());
            detail.put("status", commissionRecord.getStatus());
            detail.put("agentId", commissionRecord.getAgentId());
            detail.put("sourceOrderNo", commissionRecord.getSourceOrderNo());
            detail.put("createdAt", commissionRecord.getCreatedAt());
            return new OrderTraceContext("AGENT_COMMISSION", "代理佣金", commissionRecord.getUserId(), detail);
        }

        return new OrderTraceContext(null, null, null, Map.of());
    }

    private void appendFundOverviewCsv(StringBuilder csv, AdminFundOverviewQueryDTO query) {
        csv.append("用户ID,用户名,可用余额,冻结余额,总资产\n");
        AdminFundOverviewQueryDTO exportQuery = new AdminFundOverviewQueryDTO();
        exportQuery.setUserId(query.getUserId());
        exportQuery.setUsername(query.getUsername());
        exportQuery.setPageNum(1);
        exportQuery.setPageSize(EXPORT_MAX_ROWS);
        PageResult<AdminFundOverviewVO> page = listFundOverview(exportQuery);
        for (AdminFundOverviewVO row : page.getRecords()) {
            csv.append(csvCell(row.getUserId())).append(',')
                    .append(csvCell(row.getUsername())).append(',')
                    .append(csvCell(row.getAvailableBalance())).append(',')
                    .append(csvCell(row.getFrozenBalance())).append(',')
                    .append(csvCell(row.getTotalAssets())).append('\n');
        }
    }

    private void appendFundLedgerCsv(StringBuilder csv, AdminLedgerQueryDTO query) {
        csv.append("时间,流水号,用户ID,业务类型,方向,金额,变动前可用,变动后可用,变动前冻结,变动后冻结,业务单号,备注\n");
        AdminLedgerQueryDTO exportQuery = new AdminLedgerQueryDTO();
        exportQuery.setUserId(query.getUserId());
        exportQuery.setBizType(query.getBizType());
        exportQuery.setBizCategory(query.getBizCategory());
        exportQuery.setBizOrderNo(query.getBizOrderNo());
        exportQuery.setStartTime(query.getStartTime());
        exportQuery.setEndTime(query.getEndTime());
        exportQuery.setPageNum(1);
        exportQuery.setPageSize(EXPORT_MAX_ROWS);
        PageResult<LedgerVO> page = listFundAuditLedgers(exportQuery);
        for (LedgerVO row : page.getRecords()) {
            csv.append(csvCell(row.getCreatedAt())).append(',')
                    .append(csvCell(row.getLedgerNo())).append(',')
                    .append(csvCell(row.getUserId())).append(',')
                    .append(csvCell(row.getBizType())).append(',')
                    .append(csvCell(row.getDirection())).append(',')
                    .append(csvCell(row.getAmount())).append(',')
                    .append(csvCell(row.getBeforeAvailable())).append(',')
                    .append(csvCell(row.getAfterAvailable())).append(',')
                    .append(csvCell(row.getBeforeFrozen())).append(',')
                    .append(csvCell(row.getAfterFrozen())).append(',')
                    .append(csvCell(row.getBizOrderNo())).append(',')
                    .append(csvCell(row.getRemark())).append('\n');
        }
    }

    private void appendFundReconcileCsv(StringBuilder csv, AdminFundReconcileQueryDTO query) {
        csv.append("用户ID,账户ID,账户类型,币种,账户可用,账户冻结,流水可用,流水冻结,差异可用,差异冻结,差异金额,对账结果,说明\n");
        AdminFundReconcileQueryDTO exportQuery = new AdminFundReconcileQueryDTO();
        exportQuery.setUserId(query.getUserId());
        exportQuery.setAccountType(query.getAccountType());
        exportQuery.setConsistent(query.getConsistent());
        exportQuery.setPageNum(1);
        exportQuery.setPageSize(EXPORT_MAX_ROWS);
        PageResult<AdminWalletAuditVO> page = listFundReconcile(exportQuery);
        for (AdminWalletAuditVO row : page.getRecords()) {
            csv.append(csvCell(row.getUserId())).append(',')
                    .append(csvCell(row.getAccountId())).append(',')
                    .append(csvCell(row.getAccountType())).append(',')
                    .append(csvCell(row.getCurrency())).append(',')
                    .append(csvCell(row.getAvailableBalance())).append(',')
                    .append(csvCell(row.getFrozenBalance())).append(',')
                    .append(csvCell(row.getLedgerAvailableBalance())).append(',')
                    .append(csvCell(row.getLedgerFrozenBalance())).append(',')
                    .append(csvCell(row.getDiffAvailableAmount())).append(',')
                    .append(csvCell(row.getDiffFrozenAmount())).append(',')
                    .append(csvCell(row.getDiffAmount())).append(',')
                    .append(csvCell(Boolean.TRUE.equals(row.getConsistent()) ? "正常" : "异常")).append(',')
                    .append(csvCell(row.getRemark())).append('\n');
        }
    }

    private LocalDateTime resolveStatsEndExclusive(LocalDateTime endTime) {
        if (endTime == null) {
            return null;
        }
        return endTime.getHour() == 0 && endTime.getMinute() == 0 && endTime.getSecond() == 0
                ? endTime.plusDays(1)
                : endTime;
    }

    private LocalDateTime resolveReportStart(LocalDateTime startTime) {
        if (startTime != null) {
            return startTime;
        }
        return LocalDate.now().minusDays(29).atStartOfDay();
    }

    private LocalDateTime resolveReportEndExclusive(LocalDateTime endTime) {
        if (endTime != null) {
            return endTime.getHour() == 0 && endTime.getMinute() == 0 && endTime.getSecond() == 0
                    ? endTime.plusDays(1)
                    : endTime;
        }
        return LocalDate.now().plusDays(1).atStartOfDay();
    }

    private AdminPaymentChannelStatsVO buildChannelStatsVO(PaymentChannel channel, PaymentChannelStatsRow stats) {
        long orderCount = stats != null && stats.getOrderCount() != null ? stats.getOrderCount() : 0L;
        long successCount = stats != null && stats.getSuccessCount() != null ? stats.getSuccessCount() : 0L;
        long failCount = stats != null && stats.getFailCount() != null ? stats.getFailCount() : 0L;
        long pendingCount = stats != null && stats.getPendingCount() != null ? stats.getPendingCount() : 0L;
        BigDecimal totalAmount = stats != null && stats.getTotalAmount() != null
                ? stats.getTotalAmount() : BigDecimal.ZERO;
        BigDecimal successAmount = stats != null && stats.getSuccessAmount() != null
                ? stats.getSuccessAmount() : BigDecimal.ZERO;
        BigDecimal successFee = stats != null && stats.getSuccessFee() != null
                ? stats.getSuccessFee() : BigDecimal.ZERO;

        BigDecimal successRate = BigDecimal.ZERO;
        if (orderCount > 0) {
            successRate = BigDecimal.valueOf(successCount)
                    .multiply(BigDecimal.valueOf(100))
                    .divide(BigDecimal.valueOf(orderCount), 2, java.math.RoundingMode.HALF_UP);
        }

        PaymentChannelType channelType = PaymentChannelType.fromCode(channel.getChannelType());
        PaymentChannelStatus channelStatus = channel.getStatus() != null
                && channel.getStatus() == PaymentChannelStatus.ENABLED.getCode()
                ? PaymentChannelStatus.ENABLED : PaymentChannelStatus.DISABLED;

        return AdminPaymentChannelStatsVO.builder()
                .channelId(channel.getId())
                .channelCode(channel.getChannelCode())
                .channelName(channel.getChannelName())
                .channelType(channel.getChannelType())
                .channelTypeDesc(channelType != null ? channelType.getDesc() : channel.getChannelType())
                .direction(channel.getDirection())
                .status(channel.getStatus())
                .statusDesc(channelStatus.getDesc())
                .feeRate(channel.getFeeRate())
                .orderCount(orderCount)
                .successCount(successCount)
                .failCount(failCount)
                .pendingCount(pendingCount)
                .totalAmount(totalAmount)
                .successAmount(successAmount)
                .successFee(successFee)
                .successRate(successRate)
                .build();
    }

    private AdminRechargeReportVO buildRechargeReportVO(LocalDate reportDate,
                                                        RechargeDailyReportRow fiat,
                                                        CryptoRechargeDailyReportRow usdt) {
        long fiatOrderCount = fiat != null && fiat.getOrderCount() != null ? fiat.getOrderCount() : 0L;
        long fiatSuccessCount = fiat != null && fiat.getSuccessCount() != null ? fiat.getSuccessCount() : 0L;
        BigDecimal fiatOrderAmount = fiat != null && fiat.getOrderAmount() != null
                ? fiat.getOrderAmount() : BigDecimal.ZERO;
        BigDecimal fiatSuccessAmount = fiat != null && fiat.getSuccessAmount() != null
                ? fiat.getSuccessAmount() : BigDecimal.ZERO;

        long usdtOrderCount = usdt != null && usdt.getOrderCount() != null ? usdt.getOrderCount() : 0L;
        long usdtSuccessCount = usdt != null && usdt.getSuccessCount() != null ? usdt.getSuccessCount() : 0L;
        BigDecimal usdtOrderAmount = usdt != null && usdt.getOrderAmount() != null
                ? usdt.getOrderAmount() : BigDecimal.ZERO;
        BigDecimal usdtSuccessAmount = usdt != null && usdt.getSuccessAmount() != null
                ? usdt.getSuccessAmount() : BigDecimal.ZERO;

        return AdminRechargeReportVO.builder()
                .reportDate(reportDate)
                .fiatOrderCount(fiatOrderCount)
                .fiatSuccessCount(fiatSuccessCount)
                .fiatOrderAmount(fiatOrderAmount)
                .fiatSuccessAmount(fiatSuccessAmount)
                .usdtOrderCount(usdtOrderCount)
                .usdtSuccessCount(usdtSuccessCount)
                .usdtOrderAmount(usdtOrderAmount)
                .usdtSuccessAmount(usdtSuccessAmount)
                .totalSuccessAmount(fiatSuccessAmount.add(usdtSuccessAmount))
                .build();
    }

    private LambdaQueryWrapper<WithdrawOrder> buildWithdrawWrapper(AdminOrderQueryDTO query) {
        LambdaQueryWrapper<WithdrawOrder> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(query.getOrderNo())) {
            wrapper.eq(WithdrawOrder::getOrderNo, query.getOrderNo());
        }
        if (query.getUserId() != null) {
            wrapper.eq(WithdrawOrder::getUserId, query.getUserId());
        }
        if (query.getStatus() != null) {
            wrapper.eq(WithdrawOrder::getStatus, query.getStatus());
        }
        if (query.getStartTime() != null) {
            wrapper.ge(WithdrawOrder::getCreatedAt, query.getStartTime());
        }
        if (query.getEndTime() != null) {
            wrapper.le(WithdrawOrder::getCreatedAt, query.getEndTime());
        }
        wrapper.orderByDesc(WithdrawOrder::getCreatedAt);
        return wrapper;
    }

    private AdminWithdrawVO toFiatWithdrawVO(WithdrawOrder order) {
        WithdrawOrderStatus status = WithdrawOrderStatus.fromCode(order.getStatus());
        return AdminWithdrawVO.builder()
                .orderNo(order.getOrderNo())
                .userId(order.getUserId())
                .channelId(order.getChannelId())
                .withdrawType("FIAT")
                .amount(order.getAmount())
                .fee(order.getFee())
                .actualAmount(order.getActualAmount())
                .currency(order.getCurrency())
                .status(order.getStatus())
                .statusDesc(status.getDesc())
                .auditRemark(order.getAuditRemark())
                .auditAt(order.getAuditAt())
                .paidAt(order.getPaidAt())
                .createdAt(order.getCreatedAt())
                .build();
    }

    private AdminWithdrawVO toCryptoWithdrawVO(CryptoWithdraw withdraw) {
        CryptoWithdrawStatus status = CryptoWithdrawStatus.fromCode(withdraw.getStatus());
        return AdminWithdrawVO.builder()
                .orderNo(withdraw.getWithdrawNo())
                .userId(withdraw.getUserId())
                .withdrawType("USDT")
                .amount(withdraw.getAmount())
                .fee(withdraw.getFee())
                .actualAmount(withdraw.getActualAmount())
                .currency("USDT")
                .chainType(withdraw.getChainType())
                .toAddress(withdraw.getToAddress())
                .txHash(withdraw.getTxHash())
                .status(withdraw.getStatus())
                .statusDesc(status.getDesc())
                .auditRemark(withdraw.getFailReason())
                .createdAt(withdraw.getCreatedAt())
                .build();
    }

    private AdminWithdrawDetailVO toFiatWithdrawDetail(WithdrawOrder order) {
        WithdrawOrderStatus status = WithdrawOrderStatus.fromCode(order.getStatus());
        return AdminWithdrawDetailVO.builder()
                .orderNo(order.getOrderNo())
                .userId(order.getUserId())
                .channelId(order.getChannelId())
                .withdrawType("FIAT")
                .amount(order.getAmount())
                .fee(order.getFee())
                .actualAmount(order.getActualAmount())
                .currency(order.getCurrency())
                .bankInfo(order.getBankInfo())
                .status(order.getStatus())
                .statusDesc(status.getDesc())
                .auditUserId(order.getAuditUserId())
                .auditRemark(order.getAuditRemark())
                .auditAt(order.getAuditAt())
                .channelOrderNo(order.getChannelOrderNo())
                .freezeLedgerId(order.getFreezeLedgerId())
                .debitLedgerId(order.getDebitLedgerId())
                .paidAt(order.getPaidAt())
                .createdAt(order.getCreatedAt())
                .updatedAt(order.getUpdatedAt())
                .build();
    }

    private AdminActionResultVO auditFiatWithdraw(String orderNo, String action, String remark, Long operatorId) {
        WithdrawOrder order = withdrawOrderMapper.selectByOrderNoForUpdate(orderNo);
        if (order == null) {
            throw new BizException(ResultCodeEnum.ORDER_NOT_FOUND);
        }
        WithdrawOrderStatus current = WithdrawOrderStatus.fromCode(order.getStatus());
        LocalDateTime now = LocalDateTime.now();

        switch (action) {
            case "APPROVE" -> {
                if (current != WithdrawOrderStatus.PENDING_AUDIT) {
                    throw new BizException(ResultCodeEnum.PARAM_ERROR, "仅待审核订单可审核通过");
                }
                order.setStatus(WithdrawOrderStatus.APPROVED.getCode());
                order.setAuditUserId(operatorId);
                order.setAuditRemark(remark);
                order.setAuditAt(now);
                order.setUpdatedAt(now);
                withdrawOrderMapper.updateById(order);
                recordWithdrawAuditLog(operatorId, orderNo, order.getUserId(), "AUDIT_APPROVE", remark);
                return AdminActionResultVO.builder().success(true).message("法币提款审核通过").build();
            }
            case "REJECT" -> {
                if (current != WithdrawOrderStatus.PENDING_AUDIT) {
                    throw new BizException(ResultCodeEnum.PARAM_ERROR, "仅待审核订单可拒绝");
                }
                unfreezeFiatWithdraw(order, remark);
                order.setStatus(WithdrawOrderStatus.REJECTED.getCode());
                order.setAuditUserId(operatorId);
                order.setAuditRemark(remark);
                order.setAuditAt(now);
                order.setUpdatedAt(now);
                withdrawOrderMapper.updateById(order);
                recordWithdrawAuditLog(operatorId, orderNo, order.getUserId(), "AUDIT_REJECT", remark);
                return AdminActionResultVO.builder().success(true).message("法币提款已拒绝").build();
            }
            case "MARK_PAID" -> {
                if (current != WithdrawOrderStatus.APPROVED && current != WithdrawOrderStatus.PAYING) {
                    throw new BizException(ResultCodeEnum.PARAM_ERROR, "仅审核通过或打款中订单可确认打款");
                }
                LedgerResult result = settleFiatWithdraw(order, remark, operatorId);
                order.setStatus(WithdrawOrderStatus.SUCCESS.getCode());
                order.setDebitLedgerId(result.getLedgerId());
                order.setActualAmount(resolveActualAmount(order));
                order.setPaidAt(now);
                order.setUpdatedAt(now);
                withdrawOrderMapper.updateById(order);
                return AdminActionResultVO.builder().success(true).message("法币提款打款成功").build();
            }
            default -> throw new BizException(ResultCodeEnum.PARAM_ERROR, "审核动作无效");
        }
    }

    private AdminActionResultVO auditCryptoWithdraw(String orderNo, String action, String remark, Long operatorId) {
        CryptoWithdraw withdraw = cryptoWithdrawMapper.selectByWithdrawNoForUpdate(orderNo);
        if (withdraw == null) {
            throw new BizException(ResultCodeEnum.ORDER_NOT_FOUND);
        }
        CryptoWithdrawStatus current = CryptoWithdrawStatus.fromCode(withdraw.getStatus());
        LocalDateTime now = LocalDateTime.now();

        switch (action) {
            case "APPROVE" -> {
                if (current != CryptoWithdrawStatus.PENDING_AUDIT) {
                    throw new BizException(ResultCodeEnum.PARAM_ERROR, "仅待审核订单可审核通过");
                }
                withdraw.setStatus(CryptoWithdrawStatus.APPROVED.getCode());
                withdraw.setAuditUserId(operatorId);
                withdraw.setFailReason(remark);
                withdraw.setUpdatedAt(now);
                cryptoWithdrawMapper.updateById(withdraw);
                recordWithdrawAuditLog(operatorId, orderNo, withdraw.getUserId(), "AUDIT_APPROVE", remark);
                return AdminActionResultVO.builder().success(true).message("USDT提款审核通过").build();
            }
            case "REJECT" -> {
                if (current != CryptoWithdrawStatus.PENDING_AUDIT) {
                    throw new BizException(ResultCodeEnum.PARAM_ERROR, "仅待审核订单可拒绝");
                }
                unfreezeCryptoWithdraw(withdraw, remark);
                withdraw.setStatus(CryptoWithdrawStatus.REJECTED.getCode());
                withdraw.setAuditUserId(operatorId);
                withdraw.setFailReason(remark);
                withdraw.setUpdatedAt(now);
                cryptoWithdrawMapper.updateById(withdraw);
                recordWithdrawAuditLog(operatorId, orderNo, withdraw.getUserId(), "AUDIT_REJECT", remark);
                return AdminActionResultVO.builder().success(true).message("USDT提款已拒绝").build();
            }
            case "MARK_PAID" -> {
                if (current != CryptoWithdrawStatus.APPROVED
                        && current != CryptoWithdrawStatus.BROADCASTING) {
                    throw new BizException(ResultCodeEnum.PARAM_ERROR, "仅审核通过或广播中订单可确认打款");
                }
                LedgerResult result = settleCryptoWithdraw(withdraw, remark, operatorId);
                withdraw.setStatus(CryptoWithdrawStatus.SUCCESS.getCode());
                withdraw.setDebitLedgerId(result.getLedgerId());
                withdraw.setUpdatedAt(now);
                cryptoWithdrawMapper.updateById(withdraw);
                return AdminActionResultVO.builder().success(true).message("USDT提款打款成功").build();
            }
            default -> throw new BizException(ResultCodeEnum.PARAM_ERROR, "审核动作无效");
        }
    }

    private void unfreezeFiatWithdraw(WithdrawOrder order, String remark) {
        if (order.getFreezeLedgerId() == null) {
            return;
        }
        LedgerCommand command = buildFiatWithdrawCommand(order, resolveFiatFrozenAmount(order),
                "ADMIN-FIAT-UNFREEZE-" + order.getOrderNo(), remark);
        ledgerService.unfreeze(command);
    }

    private LedgerResult settleFiatWithdraw(WithdrawOrder order, String remark, Long operatorId) {
        LedgerCommand command = buildFiatWithdrawCommand(order, resolveFiatFrozenAmount(order),
                "ADMIN-FIAT-SETTLE-" + order.getOrderNo(), remark);
        command.setSettleType(SettleType.LOSE);
        command.setOperatorId(operatorId);
        return ledgerService.settle(command);
    }

    private void unfreezeCryptoWithdraw(CryptoWithdraw withdraw, String remark) {
        if (withdraw.getFreezeLedgerId() == null) {
            return;
        }
        LedgerCommand command = buildCryptoWithdrawCommand(withdraw, resolveCryptoFrozenAmount(withdraw),
                "ADMIN-CRYPTO-UNFREEZE-" + withdraw.getWithdrawNo(), remark);
        ledgerService.unfreeze(command);
    }

    private LedgerResult settleCryptoWithdraw(CryptoWithdraw withdraw, String remark, Long operatorId) {
        LedgerCommand command = buildCryptoWithdrawCommand(withdraw, resolveCryptoFrozenAmount(withdraw),
                "ADMIN-CRYPTO-SETTLE-" + withdraw.getWithdrawNo(), remark);
        command.setSettleType(SettleType.LOSE);
        command.setOperatorId(operatorId);
        return ledgerService.settle(command);
    }

    private LedgerCommand buildFiatWithdrawCommand(WithdrawOrder order, BigDecimal amount,
                                                   String idempotentKey, String remark) {
        LedgerCommand command = new LedgerCommand();
        command.setIdempotentKey(idempotentKey);
        command.setUserId(order.getUserId());
        command.setAccountType(AccountType.FIAT);
        command.setCurrency(StringUtils.hasText(order.getCurrency()) ? order.getCurrency() : "CNY");
        command.setBizType(LedgerBizType.WITHDRAW);
        command.setBizOrderNo(order.getOrderNo());
        command.setAmount(amount);
        command.setRemark(remark);
        return command;
    }

    private LedgerCommand buildCryptoWithdrawCommand(CryptoWithdraw withdraw, BigDecimal amount,
                                                     String idempotentKey, String remark) {
        LedgerCommand command = new LedgerCommand();
        command.setIdempotentKey(idempotentKey);
        command.setUserId(withdraw.getUserId());
        command.setAccountType(AccountType.USDT);
        command.setCurrency("USDT");
        command.setChainType(withdraw.getChainType());
        command.setBizType(LedgerBizType.USDT_WITHDRAW);
        command.setBizOrderNo(withdraw.getWithdrawNo());
        command.setAmount(amount);
        command.setRemark(remark);
        return command;
    }

    private BigDecimal resolveFiatFrozenAmount(WithdrawOrder order) {
        BigDecimal fee = order.getFee() != null ? order.getFee() : BigDecimal.ZERO;
        return order.getAmount().add(fee);
    }

    private BigDecimal resolveCryptoFrozenAmount(CryptoWithdraw withdraw) {
        BigDecimal fee = withdraw.getFee() != null ? withdraw.getFee() : BigDecimal.ZERO;
        return withdraw.getAmount().add(fee);
    }

    private BigDecimal resolveActualAmount(WithdrawOrder order) {
        if (order.getActualAmount() != null) {
            return order.getActualAmount();
        }
        BigDecimal fee = order.getFee() != null ? order.getFee() : BigDecimal.ZERO;
        return order.getAmount().subtract(fee);
    }

    private MatchVO toAdminMatchVO(MatchInfo match) {
        MatchStatus status = MatchStatus.fromCode(match.getMatchStatus());
        MatchBetStatus betStatus = match.getBetStatus() == MatchBetStatus.CLOSED.getCode()
                ? MatchBetStatus.CLOSED : MatchBetStatus.OPEN;
        return MatchVO.builder()
                .matchId(match.getId())
                .sportType(match.getSportType())
                .leagueName(match.getLeagueName())
                .homeTeam(match.getHomeTeam())
                .awayTeam(match.getAwayTeam())
                .homeScore(match.getHomeScore())
                .awayScore(match.getAwayScore())
                .matchStatus(match.getMatchStatus())
                .matchStatusDesc(status.getName())
                .betStatus(match.getBetStatus())
                .betStatusDesc(betStatus.getDesc())
                .startTime(match.getStartTime())
                .endTime(match.getEndTime())
                .build();
    }

    private LambdaQueryWrapper<OddsInfo> buildOddsWrapper(AdminOddsQueryDTO query) {
        LambdaQueryWrapper<OddsInfo> wrapper = new LambdaQueryWrapper<>();
        if (query.getMatchId() != null) {
            wrapper.eq(OddsInfo::getMatchId, query.getMatchId());
        }
        if (StringUtils.hasText(query.getMarketType())) {
            wrapper.eq(OddsInfo::getMarketType, query.getMarketType());
        }
        if (query.getStatus() != null) {
            wrapper.eq(OddsInfo::getStatus, query.getStatus());
        }
        wrapper.orderByAsc(OddsInfo::getMatchId, OddsInfo::getMarketType, OddsInfo::getSelection);
        return wrapper;
    }

    private AdminOddsVO toAdminOddsVO(OddsInfo odds) {
        MatchInfo match = matchInfoMapper.selectById(odds.getMatchId());
        MarketType marketType = MarketType.fromCode(odds.getMarketType());
        SelectionType selection = SelectionType.fromCode(odds.getSelection());
        OddsStatus oddsStatus = resolveOddsStatus(odds.getStatus());
        return AdminOddsVO.builder()
                .oddsId(odds.getId())
                .matchId(odds.getMatchId())
                .leagueName(match != null ? match.getLeagueName() : null)
                .homeTeam(match != null ? match.getHomeTeam() : null)
                .awayTeam(match != null ? match.getAwayTeam() : null)
                .marketType(odds.getMarketType())
                .marketTypeDesc(marketType.getDesc())
                .betType(odds.getBetType())
                .selection(odds.getSelection())
                .selectionDesc(selection.getDesc())
                .handicap(odds.getHandicap())
                .odds(odds.getOdds())
                .status(odds.getStatus())
                .statusDesc(oddsStatus.getDesc())
                .version(odds.getVersion())
                .build();
    }

    private OddsStatus resolveOddsStatus(Integer status) {
        if (status == null) {
            return OddsStatus.OPEN;
        }
        for (OddsStatus oddsStatus : OddsStatus.values()) {
            if (oddsStatus.getCode() == status) {
                return oddsStatus;
            }
        }
        return OddsStatus.OPEN;
    }

    private AdminAgentTeamNodeVO buildAgentTeamNode(AgentInfo agent) {
        User user = userMapper.selectById(agent.getUserId());
        List<AdminAgentTeamNodeVO> children = new ArrayList<>();
        for (AgentInfo childAgent : agentInfoMapper.selectByParentAgentId(agent.getId())) {
            children.add(buildAgentTeamNode(childAgent));
        }
        for (AgentRelation relation : agentRelationMapper.selectByAgentId(agent.getId())) {
            if (!Objects.equals(relation.getLevel(), AgentLevel.MEMBER.getCode())) {
                continue;
            }
            User member = userMapper.selectById(relation.getUserId());
            children.add(AdminAgentTeamNodeVO.builder()
                    .nodeType("MEMBER")
                    .userId(relation.getUserId())
                    .username(member != null ? member.getUsername() : null)
                    .level(relation.getLevel())
                    .levelDesc(AgentLevel.MEMBER.getDesc())
                    .agentPath(relation.getAgentPath())
                    .bindSource(relation.getBindSource())
                    .bindAt(relation.getCreatedAt())
                    .children(List.of())
                    .build());
        }
        return AdminAgentTeamNodeVO.builder()
                .nodeType("AGENT")
                .agentId(agent.getId())
                .userId(agent.getUserId())
                .username(user != null ? user.getUsername() : null)
                .agentCode(agent.getAgentCode())
                .agentLevel(agent.getAgentLevel())
                .level(agent.getLevel())
                .levelDesc(AgentLevel.fromCode(agent.getLevel()).getDesc())
                .parentAgentId(agent.getParentAgentId())
                .agentPath(agent.getAgentPath())
                .teamCount(agent.getTeamCount())
                .children(children)
                .build();
    }

    private List<Long> resolveAgentUserIds(Long userId) {
        if (userId != null) {
            AgentInfo agent = agentInfoMapper.selectByUserId(userId);
            if (agent == null || !isWithdrawableAgent(agent)) {
                return List.of();
            }
            return List.of(userId);
        }
        return agentInfoMapper.selectList(new LambdaQueryWrapper<AgentInfo>()
                        .in(AgentInfo::getLevel, AgentLevel.AGENT_L1.getCode(), AgentLevel.AGENT_L2.getCode())
                        .eq(AgentInfo::getStatus, 1))
                .stream()
                .map(AgentInfo::getUserId)
                .collect(Collectors.toList());
    }

    private boolean isWithdrawableAgent(AgentInfo agent) {
        return agent.getLevel() != null
                && (agent.getLevel() == AgentLevel.AGENT_L1.getCode()
                || agent.getLevel() == AgentLevel.AGENT_L2.getCode());
    }

    private AdminAgentWithdrawVO toAgentWithdrawVO(WithdrawOrder order) {
        AgentInfo agent = agentInfoMapper.selectByUserId(order.getUserId());
        AgentLevel level = agent != null ? AgentLevel.fromCode(agent.getLevel()) : AgentLevel.MEMBER;
        return AdminAgentWithdrawVO.builder()
                .orderNo(order.getOrderNo())
                .userId(order.getUserId())
                .agentCode(agent != null ? agent.getAgentCode() : null)
                .agentLevel(agent != null ? agent.getAgentLevel() : null)
                .agentLevelDesc(level.getDesc())
                .withdrawType("FIAT")
                .amount(order.getAmount())
                .fee(order.getFee())
                .currency(order.getCurrency())
                .status(order.getStatus())
                .statusDesc(WithdrawOrderStatus.fromCode(order.getStatus()).getDesc())
                .createdAt(order.getCreatedAt())
                .build();
    }

    private AdminAgentWithdrawVO toAgentCryptoWithdrawVO(CryptoWithdraw withdraw) {
        AgentInfo agent = agentInfoMapper.selectByUserId(withdraw.getUserId());
        AgentLevel level = agent != null ? AgentLevel.fromCode(agent.getLevel()) : AgentLevel.MEMBER;
        return AdminAgentWithdrawVO.builder()
                .orderNo(withdraw.getWithdrawNo())
                .userId(withdraw.getUserId())
                .agentCode(agent != null ? agent.getAgentCode() : null)
                .agentLevel(agent != null ? agent.getAgentLevel() : null)
                .agentLevelDesc(level.getDesc())
                .withdrawType("USDT")
                .amount(withdraw.getAmount())
                .fee(withdraw.getFee())
                .currency("USDT")
                .chainType(withdraw.getChainType())
                .toAddress(withdraw.getToAddress())
                .status(withdraw.getStatus())
                .statusDesc(CryptoWithdrawStatus.fromCode(withdraw.getStatus()).getDesc())
                .createdAt(withdraw.getCreatedAt())
                .build();
    }

    private AdminActivityDetailVO toAdminActivityDetailVO(ActivityConfig config) {
        ActivityType type = ActivityType.fromCode(config.getActivityType());
        ActivityStatus status = ActivityStatus.fromCode(config.getStatus());
        return AdminActivityDetailVO.builder()
                .activityId(config.getId())
                .activityCode(config.getActivityCode())
                .activityName(config.getActivityName())
                .activityType(config.getActivityType())
                .activityTypeDesc(type.getDesc())
                .description(config.getDescription())
                .rulesJson(config.getRulesJson())
                .startTime(config.getStartTime())
                .endTime(config.getEndTime())
                .budget(config.getBudget())
                .usedBudget(config.getUsedBudget())
                .status(config.getStatus())
                .statusDesc(status.getDesc())
                .createdAt(config.getCreatedAt())
                .updatedAt(config.getUpdatedAt())
                .build();
    }

    private ActivityConfig resolveActivityConfig(AdminActivityQueryDTO query) {
        if (query.getActivityId() != null) {
            ActivityConfig config = activityConfigMapper.selectById(query.getActivityId());
            if (config == null) {
                throw new BizException(ResultCodeEnum.PARAM_ERROR, "活动不存在");
            }
            return config;
        }
        if (!StringUtils.hasText(query.getActivityType())) {
            throw new BizException(ResultCodeEnum.PARAM_ERROR, "活动类型不能为空");
        }
        ActivityType type = ActivityType.fromCode(query.getActivityType());
        ActivityConfig config = activityConfigMapper.selectOne(new LambdaQueryWrapper<ActivityConfig>()
                .eq(ActivityConfig::getActivityType, type.getCode())
                .orderByDesc(ActivityConfig::getCreatedAt)
                .last("LIMIT 1"));
        if (config == null) {
            throw new BizException(ResultCodeEnum.PARAM_ERROR, "活动配置不存在");
        }
        return config;
    }

    private AdminActivityRecordVO toAdminActivityRecordVO(ActivityRecord record, ActivityConfig config) {
        return AdminActivityRecordVO.builder()
                .recordId(record.getId())
                .recordNo(record.getRecordNo())
                .activityId(record.getActivityId())
                .activityCode(config.getActivityCode())
                .activityName(config.getActivityName())
                .userId(record.getUserId())
                .targetAmount(record.getTargetAmount())
                .currentAmount(record.getCurrentAmount())
                .rewardAmount(record.getRewardAmount())
                .status(record.getStatus())
                .statusDesc(resolveActivityRecordStatusDesc(record.getStatus()))
                .progressJson(record.getProgressJson())
                .createdAt(record.getCreatedAt())
                .rewardedAt(record.getRewardedAt())
                .build();
    }

    private AdminCheckInRecordVO toAdminCheckInRecordVO(CheckInRecord record) {
        return AdminCheckInRecordVO.builder()
                .id(record.getId())
                .userId(record.getUserId())
                .checkInDate(record.getCheckInDate())
                .streakDay(record.getStreakDay())
                .rewardAmount(record.getRewardAmount())
                .rewardRecordId(record.getRewardRecordId())
                .createdAt(record.getCreatedAt())
                .build();
    }

    private String resolveActivityRecordStatusDesc(Integer status) {
        if (status == null) {
            return ActivityRecordStatus.IN_PROGRESS.getDesc();
        }
        for (ActivityRecordStatus recordStatus : ActivityRecordStatus.values()) {
            if (recordStatus.getCode() == status) {
                return recordStatus.getDesc();
            }
        }
        return ActivityRecordStatus.IN_PROGRESS.getDesc();
    }

    private AdminPaymentChannelVO toAdminPaymentChannelVO(PaymentChannel channel) {
        PaymentChannelType channelType = PaymentChannelType.fromCode(channel.getChannelType());
        PaymentChannelStatus channelStatus = channel.getStatus() != null
                && channel.getStatus() == PaymentChannelStatus.ENABLED.getCode()
                ? PaymentChannelStatus.ENABLED : PaymentChannelStatus.DISABLED;
        return AdminPaymentChannelVO.builder()
                .channelId(channel.getId())
                .channelCode(channel.getChannelCode())
                .channelName(channel.getChannelName())
                .channelType(channel.getChannelType())
                .channelTypeDesc(channelType != null ? channelType.getDesc() : channel.getChannelType())
                .direction(channel.getDirection())
                .merchantId(channel.getMerchantId())
                .apiKeyMasked(maskApiKey(channel.getApiKey()))
                .callbackUrl(channel.getCallbackUrl())
                .settlementType(channel.getSettlementType())
                .feeRate(channel.getFeeRate())
                .minAmount(channel.getMinAmount())
                .maxAmount(channel.getMaxAmount())
                .status(channel.getStatus())
                .statusDesc(channelStatus.getDesc())
                .configJson(channel.getConfigJson())
                .updatedAt(channel.getUpdatedAt())
                .build();
    }

    private String maskApiKey(String apiKey) {
        if (!StringUtils.hasText(apiKey)) {
            return "—";
        }
        if (apiKey.length() <= 4) {
            return "****";
        }
        return "****" + apiKey.substring(apiKey.length() - 4);
    }

    private String normalizeConfigKey(String configKey) {
        if (!StringUtils.hasText(configKey)) {
            throw new BizException(ResultCodeEnum.PARAM_ERROR, "配置键不能为空");
        }
        return configKey.trim().toUpperCase();
    }

    private void validateConfigJson(String configJson) {
        if (!StringUtils.hasText(configJson)) {
            throw new BizException(ResultCodeEnum.PARAM_ERROR, "配置内容不能为空");
        }
        try {
            OBJECT_MAPPER.readTree(configJson);
        } catch (Exception ex) {
            throw new BizException(ResultCodeEnum.PARAM_ERROR, "配置 JSON 格式无效");
        }
    }

    private String defaultConfigDescription(String configKey) {
        return switch (configKey) {
            case CONFIG_USDT_CHAIN -> "USDT 链确认数与提现手续费";
            case CONFIG_ODDS -> "体育赔率与模拟器配置";
            case CONFIG_LIMIT -> "投注与充提限额";
            case CONFIG_REBATE -> "各业务线返水比例";
            case CONFIG_AGENT_COMMISSION -> "代理默认佣金比例";
            default -> "系统配置";
        };
    }

    private String defaultConfigJson(String configKey) {
        try {
            return switch (configKey) {
                case CONFIG_USDT_CHAIN -> OBJECT_MAPPER.writeValueAsString(Map.of(
                        "trc20Confirmations", cryptoProperties.getTrc20Confirmations(),
                        "erc20Confirmations", cryptoProperties.getErc20Confirmations(),
                        "bep20Confirmations", cryptoProperties.getBep20Confirmations(),
                        "withdrawFeeTrc20", cryptoProperties.getWithdrawFeeTrc20(),
                        "withdrawFeeErc20", cryptoProperties.getWithdrawFeeErc20(),
                        "withdrawFeeBep20", cryptoProperties.getWithdrawFeeBep20(),
                        "hotWalletBalance", cryptoProperties.getHotWalletBalance()
                ));
                case CONFIG_ODDS -> OBJECT_MAPPER.writeValueAsString(Map.of(
                        "simulatorEnabled", sportsbookProperties.isSimulatorEnabled(),
                        "devDataSeedEnabled", sportsbookProperties.isDevDataSeedEnabled(),
                        "maxParlayCount", sportsbookProperties.getMaxParlayCount()
                ));
                case CONFIG_LIMIT -> OBJECT_MAPPER.writeValueAsString(Map.of(
                        "minStake", sportsbookProperties.getMinStake(),
                        "maxStake", sportsbookProperties.getMaxStake(),
                        "minRecharge", new BigDecimal("10.0000"),
                        "maxRecharge", new BigDecimal("50000.0000"),
                        "minWithdraw", new BigDecimal("100.0000"),
                        "maxWithdraw", new BigDecimal("50000.0000")
                ));
                case CONFIG_REBATE -> OBJECT_MAPPER.writeValueAsString(Map.of(
                        "sportRebateRate", new BigDecimal("0.0050"),
                        "casinoRebateRate", new BigDecimal("0.0080"),
                        "slotRebateRate", new BigDecimal("0.0100"),
                        "lotteryRebateRate", new BigDecimal("0.0030")
                ));
                case CONFIG_AGENT_COMMISSION -> OBJECT_MAPPER.writeValueAsString(Map.of(
                        "defaultL1Rate", agentProperties.getDefaultL1Rate(),
                        "defaultL2Rate", agentProperties.getDefaultL2Rate(),
                        "commissionSettleImmediate", agentProperties.isCommissionSettleImmediate()
                ));
                default -> throw new BizException(ResultCodeEnum.PARAM_ERROR, "不支持的配置键: " + configKey);
            };
        } catch (BizException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new BizException(ResultCodeEnum.PARAM_ERROR, "默认配置生成失败");
        }
    }

    @Override
    public PageResult<AdminLoginLogVO> listAdminLoginLogs(AdminAuditLogQueryDTO query) {
        List<Long> adminUserIds = userProfileMapper.selectList(new LambdaQueryWrapper<UserProfile>()
                        .in(UserProfile::getRole, AdminRole.ADMIN.getCode(), AdminRole.OPERATOR.getCode(),
                                AdminRole.AUDITOR.getCode()))
                .stream()
                .map(UserProfile::getUserId)
                .collect(Collectors.toList());
        if (adminUserIds.isEmpty()) {
            return PageResult.of(0L, List.of());
        }

        LambdaQueryWrapper<LoginLog> wrapper = new LambdaQueryWrapper<>();
        wrapper.in(LoginLog::getUserId, adminUserIds);
        if (query.getUserId() != null) {
            wrapper.eq(LoginLog::getUserId, query.getUserId());
        }
        if (StringUtils.hasText(query.getUsername())) {
            wrapper.like(LoginLog::getUsername, query.getUsername().trim());
        }
        if (StringUtils.hasText(query.getIp())) {
            wrapper.eq(LoginLog::getLoginIp, query.getIp().trim());
        }
        if (query.getLoginStatus() != null) {
            wrapper.eq(LoginLog::getLoginStatus, query.getLoginStatus());
        }
        if (query.getStartTime() != null) {
            wrapper.ge(LoginLog::getLoginAt, query.getStartTime());
        }
        if (query.getEndTime() != null) {
            wrapper.le(LoginLog::getLoginAt, query.getEndTime());
        }
        wrapper.orderByDesc(LoginLog::getLoginAt);

        Page<LoginLog> page = loginLogMapper.selectPage(
                new Page<>(query.getPageNum(), query.getPageSize()), wrapper);
        Map<Long, UserProfile> profileMap = loadProfileMap(page.getRecords().stream()
                .map(LoginLog::getUserId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet()));
        List<AdminLoginLogVO> records = page.getRecords().stream()
                .map(item -> toAdminLoginLogVO(item, profileMap.get(item.getUserId())))
                .collect(Collectors.toList());
        return PageResult.of(page.getTotal(), records);
    }

    @Override
    public PageResult<AdminOperationLogVO> listOperationLogs(AdminAuditLogQueryDTO query) {
        LambdaQueryWrapper<OperationLog> wrapper = buildOperationLogWrapper(query);
        Page<OperationLog> page = operationLogMapper.selectPage(
                new Page<>(query.getPageNum(), query.getPageSize()), wrapper);
        List<AdminOperationLogVO> records = page.getRecords().stream()
                .map(this::toAdminOperationLogVO)
                .collect(Collectors.toList());
        return PageResult.of(page.getTotal(), records);
    }

    @Override
    public PageResult<AdminAuditRecordVO> listAuditRecords(AdminAuditLogQueryDTO query) {
        LambdaQueryWrapper<OperationLog> wrapper = buildOperationLogWrapper(query);
        wrapper.in(OperationLog::getAction, AUDIT_ACTIONS);
        if (StringUtils.hasText(query.getAuditResult())) {
            wrapper.eq(OperationLog::getAction, query.getAuditResult().trim().toUpperCase());
        }
        if (StringUtils.hasText(query.getBizOrderNo())) {
            wrapper.eq(OperationLog::getTargetId, query.getBizOrderNo().trim());
        }
        Page<OperationLog> page = operationLogMapper.selectPage(
                new Page<>(query.getPageNum(), query.getPageSize()), wrapper);
        List<AdminAuditRecordVO> records = page.getRecords().stream()
                .map(this::toAdminAuditRecordVO)
                .collect(Collectors.toList());
        return PageResult.of(page.getTotal(), records);
    }

    @Override
    public byte[] exportAuditLogs(String logType, AdminAuditLogQueryDTO query) {
        String normalized = logType == null ? "" : logType.trim().toUpperCase();
        StringBuilder csv = new StringBuilder();
        csv.append('\uFEFF');
        switch (normalized) {
            case "ADMIN_LOGIN" -> appendAdminLoginCsv(csv, query);
            case "OPERATION" -> appendOperationCsv(csv, query);
            case "FUND" -> appendFundCsv(csv, query);
            case "AUDIT" -> appendAuditCsv(csv, query);
            default -> throw new BizException(ResultCodeEnum.PARAM_ERROR, "不支持的日志类型: " + logType);
        }
        return csv.toString().getBytes(StandardCharsets.UTF_8);
    }

    @Override
    public String resolveAuditExportFilename(String logType) {
        String normalized = logType == null ? "logs" : logType.trim().toLowerCase();
        return "audit_" + normalized + ".csv";
    }

    private Map<Long, UserProfile> loadProfileMap(Set<Long> userIds) {
        if (userIds == null || userIds.isEmpty()) {
            return Map.of();
        }
        return userProfileMapper.selectList(new LambdaQueryWrapper<UserProfile>()
                        .in(UserProfile::getUserId, userIds))
                .stream()
                .collect(Collectors.toMap(UserProfile::getUserId, profile -> profile, (a, b) -> a));
    }

    private LambdaQueryWrapper<OperationLog> buildOperationLogWrapper(AdminAuditLogQueryDTO query) {
        LambdaQueryWrapper<OperationLog> wrapper = new LambdaQueryWrapper<>();
        if (query.getOperatorId() != null) {
            wrapper.eq(OperationLog::getOperatorId, query.getOperatorId());
        }
        if (StringUtils.hasText(query.getOperatorName())) {
            wrapper.like(OperationLog::getOperatorName, query.getOperatorName().trim());
        }
        if (StringUtils.hasText(query.getModule())) {
            wrapper.eq(OperationLog::getModule, query.getModule().trim().toUpperCase());
        }
        if (StringUtils.hasText(query.getAction())) {
            wrapper.eq(OperationLog::getAction, query.getAction().trim().toUpperCase());
        }
        if (StringUtils.hasText(query.getIp())) {
            wrapper.eq(OperationLog::getIp, query.getIp().trim());
        }
        if (query.getStartTime() != null) {
            wrapper.ge(OperationLog::getCreatedAt, query.getStartTime());
        }
        if (query.getEndTime() != null) {
            wrapper.le(OperationLog::getCreatedAt, query.getEndTime());
        }
        wrapper.orderByDesc(OperationLog::getCreatedAt);
        return wrapper;
    }

    private AdminLoginLogVO toAdminLoginLogVO(LoginLog log, UserProfile profile) {
        String role = profile != null ? profile.getRole() : null;
        AdminRole adminRole = resolveAdminRole(role);
        LoginStatus status = log.getLoginStatus() != null && log.getLoginStatus() == LoginStatus.SUCCESS.getCode()
                ? LoginStatus.SUCCESS : LoginStatus.FAIL;
        return AdminLoginLogVO.builder()
                .id(log.getId())
                .userId(log.getUserId())
                .username(log.getUsername())
                .role(role)
                .roleDesc(adminRole != null ? adminRole.getDesc() : role)
                .loginIp(log.getLoginIp())
                .deviceType(log.getDeviceType())
                .loginStatus(log.getLoginStatus())
                .loginStatusDesc(status.getDesc())
                .failReason(log.getFailReason())
                .loginAt(log.getLoginAt())
                .build();
    }

    private AdminRole resolveAdminRole(String role) {
        if (!StringUtils.hasText(role)) {
            return null;
        }
        for (AdminRole adminRole : AdminRole.values()) {
            if (adminRole.getCode().equalsIgnoreCase(role)) {
                return adminRole;
            }
        }
        return null;
    }

    private AdminOperationLogVO toAdminOperationLogVO(OperationLog log) {
        return AdminOperationLogVO.builder()
                .id(log.getId())
                .operatorId(log.getOperatorId())
                .operatorName(log.getOperatorName())
                .module(log.getModule())
                .moduleDesc(resolveModuleDesc(log.getModule()))
                .action(log.getAction())
                .actionDesc(resolveActionDesc(log.getAction()))
                .targetType(log.getTargetType())
                .targetId(log.getTargetId())
                .requestMethod(log.getRequestMethod())
                .requestUrl(log.getRequestUrl())
                .requestParams(log.getRequestParams())
                .responseCode(log.getResponseCode())
                .ip(log.getIp())
                .durationMs(log.getDurationMs())
                .createdAt(log.getCreatedAt())
                .build();
    }

    private AdminAuditRecordVO toAdminAuditRecordVO(OperationLog log) {
        return AdminAuditRecordVO.builder()
                .id(log.getId())
                .auditType(log.getModule())
                .auditTypeDesc(resolveModuleDesc(log.getModule()))
                .bizOrderNo(log.getTargetId())
                .targetUserId(parseTargetUserId(log.getRequestParams()))
                .operatorId(log.getOperatorId())
                .operatorName(log.getOperatorName())
                .auditResult(log.getAction())
                .auditResultDesc(resolveActionDesc(log.getAction()))
                .remark(log.getRequestParams())
                .auditAt(log.getCreatedAt())
                .build();
    }

    private Long parseTargetUserId(String requestParams) {
        if (!StringUtils.hasText(requestParams)) {
            return null;
        }
        try {
            Map<?, ?> map = OBJECT_MAPPER.readValue(requestParams, Map.class);
            Object userId = map.get("userId");
            if (userId == null) {
                return null;
            }
            return Long.valueOf(String.valueOf(userId));
        } catch (Exception ex) {
            return null;
        }
    }

    private String resolveModuleDesc(String module) {
        if (!StringUtils.hasText(module)) {
            return "—";
        }
        return switch (module.toUpperCase()) {
            case "AUTH" -> "认证";
            case "USER" -> "会员";
            case "WALLET" -> "钱包";
            case "WITHDRAW" -> "提款";
            case "PAYMENT" -> "支付";
            case "ACTIVITY" -> "活动";
            case "SYSTEM" -> "系统";
            case "AGENT" -> "代理";
            default -> module;
        };
    }

    private String resolveActionDesc(String action) {
        if (!StringUtils.hasText(action)) {
            return "—";
        }
        return switch (action.toUpperCase()) {
            case "LOGIN" -> "登录";
            case "LOGOUT" -> "退出";
            case "AUDIT_APPROVE" -> "审核通过";
            case "AUDIT_REJECT" -> "审核拒绝";
            case "ADJUST" -> "人工调账";
            case "FREEZE" -> "冻结";
            case "UNFREEZE" -> "解冻";
            case "REISSUE" -> "补发奖励";
            case "RECHARGE_CONFIRM" -> "充值确认";
            case "SAVE" -> "保存配置";
            default -> action;
        };
    }

    private void appendAdminLoginCsv(StringBuilder csv, AdminAuditLogQueryDTO query) {
        csv.append("登录时间,用户ID,账号,角色,IP,设备,状态,失败原因\n");
        AdminAuditLogQueryDTO exportQuery = copyExportQuery(query);
        exportQuery.setPageNum(1);
        exportQuery.setPageSize(EXPORT_MAX_ROWS);
        PageResult<AdminLoginLogVO> page = listAdminLoginLogs(exportQuery);
        for (AdminLoginLogVO row : page.getRecords()) {
            csv.append(csvCell(row.getLoginAt())).append(',')
                    .append(csvCell(row.getUserId())).append(',')
                    .append(csvCell(row.getUsername())).append(',')
                    .append(csvCell(row.getRoleDesc())).append(',')
                    .append(csvCell(row.getLoginIp())).append(',')
                    .append(csvCell(row.getDeviceType())).append(',')
                    .append(csvCell(row.getLoginStatusDesc())).append(',')
                    .append(csvCell(row.getFailReason())).append('\n');
        }
    }

    private void appendOperationCsv(StringBuilder csv, AdminAuditLogQueryDTO query) {
        csv.append("操作时间,操作人ID,操作人,模块,操作,目标类型,目标ID,IP,耗时(ms)\n");
        AdminAuditLogQueryDTO exportQuery = copyExportQuery(query);
        exportQuery.setPageNum(1);
        exportQuery.setPageSize(EXPORT_MAX_ROWS);
        PageResult<AdminOperationLogVO> page = listOperationLogs(exportQuery);
        for (AdminOperationLogVO row : page.getRecords()) {
            csv.append(csvCell(row.getCreatedAt())).append(',')
                    .append(csvCell(row.getOperatorId())).append(',')
                    .append(csvCell(row.getOperatorName())).append(',')
                    .append(csvCell(row.getModuleDesc())).append(',')
                    .append(csvCell(row.getActionDesc())).append(',')
                    .append(csvCell(row.getTargetType())).append(',')
                    .append(csvCell(row.getTargetId())).append(',')
                    .append(csvCell(row.getIp())).append(',')
                    .append(csvCell(row.getDurationMs())).append('\n');
        }
    }

    private void appendFundCsv(StringBuilder csv, AdminAuditLogQueryDTO query) {
        csv.append("时间,流水号,用户ID,业务类型,方向,金额,业务单号,备注\n");
        AdminLedgerQueryDTO ledgerQuery = new AdminLedgerQueryDTO();
        ledgerQuery.setPageNum(1);
        ledgerQuery.setPageSize(EXPORT_MAX_ROWS);
        ledgerQuery.setUserId(query.getUserId());
        ledgerQuery.setBizType(query.getBizType());
        ledgerQuery.setBizOrderNo(query.getBizOrderNo());
        ledgerQuery.setStartTime(query.getStartTime());
        ledgerQuery.setEndTime(query.getEndTime());
        PageResult<LedgerVO> page = listLedgers(ledgerQuery);
        for (LedgerVO row : page.getRecords()) {
            csv.append(csvCell(row.getCreatedAt())).append(',')
                    .append(csvCell(row.getLedgerNo())).append(',')
                    .append(csvCell(row.getUserId())).append(',')
                    .append(csvCell(row.getBizType())).append(',')
                    .append(csvCell(row.getDirection())).append(',')
                    .append(csvCell(row.getAmount())).append(',')
                    .append(csvCell(row.getBizOrderNo())).append(',')
                    .append(csvCell(row.getRemark())).append('\n');
        }
    }

    private void appendAuditCsv(StringBuilder csv, AdminAuditLogQueryDTO query) {
        csv.append("审核时间,审核类型,业务单号,目标用户ID,操作人,审核结果,备注\n");
        AdminAuditLogQueryDTO exportQuery = copyExportQuery(query);
        exportQuery.setPageNum(1);
        exportQuery.setPageSize(EXPORT_MAX_ROWS);
        PageResult<AdminAuditRecordVO> page = listAuditRecords(exportQuery);
        for (AdminAuditRecordVO row : page.getRecords()) {
            csv.append(csvCell(row.getAuditAt())).append(',')
                    .append(csvCell(row.getAuditTypeDesc())).append(',')
                    .append(csvCell(row.getBizOrderNo())).append(',')
                    .append(csvCell(row.getTargetUserId())).append(',')
                    .append(csvCell(row.getOperatorName())).append(',')
                    .append(csvCell(row.getAuditResultDesc())).append(',')
                    .append(csvCell(row.getRemark())).append('\n');
        }
    }

    private AdminAuditLogQueryDTO copyExportQuery(AdminAuditLogQueryDTO query) {
        AdminAuditLogQueryDTO copy = new AdminAuditLogQueryDTO();
        copy.setOperatorId(query.getOperatorId());
        copy.setOperatorName(query.getOperatorName());
        copy.setUsername(query.getUsername());
        copy.setUserId(query.getUserId());
        copy.setModule(query.getModule());
        copy.setAction(query.getAction());
        copy.setBizType(query.getBizType());
        copy.setBizOrderNo(query.getBizOrderNo());
        copy.setIp(query.getIp());
        copy.setLoginStatus(query.getLoginStatus());
        copy.setAuditResult(query.getAuditResult());
        copy.setStartTime(query.getStartTime());
        copy.setEndTime(query.getEndTime());
        return copy;
    }

    private String csvCell(Object value) {
        if (value == null) {
            return "";
        }
        String text = String.valueOf(value).replace("\"", "\"\"");
        if (text.contains(",") || text.contains("\"") || text.contains("\n")) {
            return "\"" + text + "\"";
        }
        return text;
    }

    private void recordWithdrawAuditLog(Long operatorId, String orderNo, Long userId,
                                        String action, String remark) {
        try {
            recordOperationLog(operatorId, "WITHDRAW", action, "WITHDRAW_ORDER", orderNo,
                    OBJECT_MAPPER.writeValueAsString(Map.of(
                            "userId", userId,
                            "remark", remark != null ? remark : ""
                    )));
        } catch (Exception ex) {
            recordOperationLog(operatorId, "WITHDRAW", action, "WITHDRAW_ORDER", orderNo, remark);
        }
    }

    private void recordOperationLog(Long operatorId, String module, String action,
                                    String targetType, String targetId, String requestParams) {
        User operator = operatorId != null ? userMapper.selectById(operatorId) : null;
        OperationLog log = new OperationLog();
        log.setOperatorId(operatorId);
        log.setOperatorName(operator != null ? operator.getUsername() : null);
        log.setModule(module);
        log.setAction(action);
        log.setTargetType(targetType);
        log.setTargetId(targetId);
        log.setRequestParams(requestParams);
        log.setResponseCode(0);
        log.setCreatedAt(LocalDateTime.now());
        operationLogMapper.insert(log);
    }
}
