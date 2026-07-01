package com.sportbet.sportsbook.service;

import com.sportbet.common.enums.ResultCodeEnum;
import com.sportbet.common.exception.BizException;
import com.sportbet.common.util.SnowflakeIdGenerator;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sportbet.sportsbook.domain.dto.BetCreateDTO;
import com.sportbet.sportsbook.domain.dto.BetSelectionDTO;
import com.sportbet.sportsbook.domain.dto.MatchQueryDTO;
import com.sportbet.sportsbook.domain.dto.OrderQueryDTO;
import com.sportbet.sportsbook.domain.dto.ResultCallbackDTO;
import com.sportbet.sportsbook.domain.entity.BetDetail;
import com.sportbet.sportsbook.domain.entity.BetOrder;
import com.sportbet.sportsbook.domain.entity.MatchInfo;
import com.sportbet.sportsbook.domain.entity.OddsInfo;
import com.sportbet.outbox.domain.enums.OutboxEventType;
import com.sportbet.risk.domain.enums.RiskDecisionEnum;
import com.sportbet.risk.domain.vo.RiskEvaluateVO;
import com.sportbet.sportsbook.domain.enums.BetOrderStatus;
import com.sportbet.sportsbook.domain.enums.MatchBetStatus;
import com.sportbet.sportsbook.domain.enums.MatchStatus;
import com.sportbet.sportsbook.domain.enums.OddsStatus;
import com.sportbet.sportsbook.domain.enums.SettleResult;
import com.sportbet.sportsbook.domain.vo.BetCreateVO;
import com.sportbet.sportsbook.mapper.BetDetailMapper;
import com.sportbet.sportsbook.mapper.BetOrderMapper;
import com.sportbet.sportsbook.mapper.MatchInfoMapper;
import com.sportbet.sportsbook.mapper.OddsInfoMapper;
import com.sportbet.sportsbook.mq.SportsbookMqProducer;
import com.sportbet.sportsbook.properties.SportsbookProperties;
import com.sportbet.sportsbook.service.impl.SportsbookServiceImpl;
import com.sportbet.sportsbook.util.SportsbookSignUtil;
import com.sportbet.wallet.domain.dto.LedgerCommand;
import com.sportbet.wallet.domain.enums.SettleType;
import com.sportbet.wallet.domain.vo.LedgerResult;
import com.sportbet.wallet.service.LedgerService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class SportsbookServiceTest {

    private static final String API_KEY = "sportbet-sportsbook-result-secret";
    private static final Long MATCH_ID = 1001L;
    private static final Long ODDS_ID = 2001L;

    @Mock
    private MatchInfoMapper matchInfoMapper;
    @Mock
    private OddsInfoMapper oddsInfoMapper;
    @Mock
    private BetOrderMapper betOrderMapper;
    @Mock
    private BetDetailMapper betDetailMapper;
    @Mock
    private LedgerService ledgerService;
    @Mock
    private SportsbookIdempotentService idempotentService;
    @Mock
    private SportsbookMqProducer sportsbookMqProducer;
    @Mock
    private SnowflakeIdGenerator snowflakeIdGenerator;
    @Mock
    private com.sportbet.outbox.service.OutboxService outboxService;
    @Mock
    private com.sportbet.risk.service.RiskEngineService riskEngineService;
    @Mock
    private com.sportbet.risk.exposure.service.RiskExposureService riskExposureService;
    @Mock
    private com.sportbet.risk.limit.service.LimitEngineService limitEngineService;
    @Mock
    private com.sportbet.wallet.support.FundAuditTraceService fundAuditTraceService;
    @Mock
    private com.fasterxml.jackson.databind.ObjectMapper objectMapper;

    @InjectMocks
    private SportsbookServiceImpl sportsbookService;

    private SportsbookProperties properties;
    private MatchInfo preMatch;
    private MatchInfo liveMatch;
    private OddsInfo preMatchOdds;
    private OddsInfo liveOdds;

    @BeforeEach
    void setUp() throws Exception {
        properties = new SportsbookProperties();
        properties.setApiKey(API_KEY);

        sportsbookService = new SportsbookServiceImpl(
                matchInfoMapper, oddsInfoMapper, betOrderMapper, betDetailMapper,
                ledgerService, properties, idempotentService, sportsbookMqProducer, snowflakeIdGenerator,
                outboxService, riskEngineService, riskExposureService, limitEngineService,
                fundAuditTraceService, objectMapper);

        preMatch = buildMatch(MATCH_ID, MatchStatus.NOT_STARTED.getCode(), MatchBetStatus.OPEN.getCode());
        liveMatch = buildMatch(1002L, MatchStatus.LIVE.getCode(), MatchBetStatus.OPEN.getCode());
        preMatchOdds = buildOdds(ODDS_ID, MATCH_ID, "PRE_MATCH", new BigDecimal("2.1000"), 1);
        liveOdds = buildOdds(2002L, 1002L, "LIVE", new BigDecimal("1.8500"), 5);

        RiskEvaluateVO allowRisk = new RiskEvaluateVO();
        allowRisk.setDecision(RiskDecisionEnum.ALLOW.name());
        when(riskEngineService.evaluate(any())).thenReturn(allowRisk);
        when(limitEngineService.checkBetLimits(any())).thenReturn(
                com.sportbet.risk.limit.domain.dto.LimitCheckResult.allow());
        when(objectMapper.writeValueAsString(any())).thenReturn("{}");

        when(idempotentService.withIdempotentLock(anyLong(), anyLong(), any(), any())).thenAnswer(invocation -> {
            java.util.function.Supplier<?> supplier = invocation.getArgument(3);
            return supplier.get();
        });
        when(idempotentService.resolveExistingBet(anyLong(), any())).thenReturn(null);

        com.sportbet.risk.exposure.domain.vo.ExposureCheckResult exposureOk =
                com.sportbet.risk.exposure.domain.vo.ExposureCheckResult.builder().allowed(true).build();
        when(riskExposureService.checkExposure(any())).thenReturn(exposureOk);
        when(riskExposureService.reserveExposure(any())).thenReturn(
                com.sportbet.risk.exposure.domain.vo.ExposureReserveResult.builder()
                        .reservationNo("EXP-TEST").bizOrderNo("BO-TEST").state("RESERVED").build());

        com.sportbet.wallet.domain.vo.LedgerResult freezeOk = com.sportbet.wallet.domain.vo.LedgerResult.builder()
                .success(true).ledgerId(88001L).build();
        when(ledgerService.freeze(any())).thenReturn(freezeOk);
        when(betOrderMapper.transitionToSettled(any(), anyInt(), anyInt(), any(), any())).thenReturn(1);
        when(oddsInfoMapper.selectById(ODDS_ID)).thenReturn(preMatchOdds);
        when(oddsInfoMapper.selectById(2002L)).thenReturn(liveOdds);
        when(oddsInfoMapper.selectById(anyLong())).thenReturn(preMatchOdds);
    }

    @Test
    void placeBet_preMatch_success() {
        BetCreateDTO request = buildBetRequest("PRE_MATCH", preMatchOdds.getOdds(), preMatchOdds.getVersion());

        when(oddsInfoMapper.selectByIdForUpdate(ODDS_ID)).thenReturn(preMatchOdds);
        when(matchInfoMapper.selectById(MATCH_ID)).thenReturn(preMatch);
        when(snowflakeIdGenerator.nextId()).thenReturn(90001L);
        doAnswer(inv -> {
            BetOrder order = inv.getArgument(0);
            order.setId(10L);
            return 1;
        }).when(betOrderMapper).insert(any(BetOrder.class));
        BetCreateVO result = sportsbookService.placeBet(3001L, "127.0.0.1", request);

        assertNotNull(result.getOrderNo());
        assertEquals(BetOrderStatus.FROZEN.getCode(), result.getStatus());
        assertEquals(new BigDecimal("210.0000"), result.getPotentialWin());
        verify(ledgerService).freeze(any());
        verify(riskExposureService).commitExposure(any());
        verify(betDetailMapper).insert(any(BetDetail.class));
        verify(outboxService, never()).save(any(), any(), any(), any(), any());
    }

    @Test
    void placeBet_live_success() {
        BetCreateDTO request = buildLiveBetRequest(liveOdds.getOdds(), liveOdds.getVersion());

        when(oddsInfoMapper.selectByIdForUpdate(2002L)).thenReturn(liveOdds);
        when(matchInfoMapper.selectById(1002L)).thenReturn(liveMatch);
        when(snowflakeIdGenerator.nextId()).thenReturn(90002L);
        doAnswer(inv -> {
            BetOrder order = inv.getArgument(0);
            order.setId(11L);
            return 1;
        }).when(betOrderMapper).insert(any(BetOrder.class));
        BetCreateVO result = sportsbookService.placeBet(3001L, "127.0.0.1", request);

        assertEquals("LIVE", result.getBetType());
        assertEquals(BetOrderStatus.FROZEN.getCode(), result.getStatus());
        verify(ledgerService).freeze(any());
    }

    @Test
    void placeBet_oddsChanged() {
        BetCreateDTO request = buildBetRequest("PRE_MATCH", new BigDecimal("1.9000"), preMatchOdds.getVersion());

        when(oddsInfoMapper.selectByIdForUpdate(ODDS_ID)).thenReturn(preMatchOdds);
        when(matchInfoMapper.selectById(MATCH_ID)).thenReturn(preMatch);

        BizException ex = assertThrows(BizException.class,
                () -> sportsbookService.placeBet(3001L, "127.0.0.1", request));
        assertEquals(ResultCodeEnum.ODDS_CHANGED.getCode(), ex.getCode());
        verify(ledgerService, never()).freeze(any());
    }

    @Test
    void placeBet_syncFreeze_frozenStatus() {
        BetCreateDTO request = buildBetRequest("PRE_MATCH", preMatchOdds.getOdds(), preMatchOdds.getVersion());

        when(oddsInfoMapper.selectByIdForUpdate(ODDS_ID)).thenReturn(preMatchOdds);
        when(matchInfoMapper.selectById(MATCH_ID)).thenReturn(preMatch);
        when(snowflakeIdGenerator.nextId()).thenReturn(90003L);
        doAnswer(inv -> {
            BetOrder order = inv.getArgument(0);
            order.setId(12L);
            return 1;
        }).when(betOrderMapper).insert(any(BetOrder.class));

        BetCreateVO result = sportsbookService.placeBet(3001L, "127.0.0.1", request);

        assertEquals(BetOrderStatus.FROZEN.getCode(), result.getStatus());
        verify(ledgerService).freeze(any());
        verify(riskExposureService).commitExposure(any());
    }

    @Test
    void placeBet_duplicateIdempotent() {
        BetCreateDTO request = buildBetRequest("PRE_MATCH", preMatchOdds.getOdds(), preMatchOdds.getVersion());
        request.setIdempotentKey("IDEM-001");

        BetCreateVO cached = BetCreateVO.builder().orderNo("BO-CACHED").build();
        when(idempotentService.resolveExistingBet(3001L, "IDEM-001")).thenReturn(cached);

        BetCreateVO result = sportsbookService.placeBet(3001L, "127.0.0.1", request);

        assertEquals("BO-CACHED", result.getOrderNo());
        verify(betOrderMapper, never()).insert(any());
    }

    @Test
    void placeBet_matchClosed() {
        preMatch.setBetStatus(MatchBetStatus.CLOSED.getCode());
        BetCreateDTO request = buildBetRequest("PRE_MATCH", preMatchOdds.getOdds(), preMatchOdds.getVersion());

        when(idempotentService.getCachedBet(3001L, null)).thenReturn(null);
        when(oddsInfoMapper.selectByIdForUpdate(ODDS_ID)).thenReturn(preMatchOdds);
        when(matchInfoMapper.selectById(MATCH_ID)).thenReturn(preMatch);

        BizException ex = assertThrows(BizException.class,
                () -> sportsbookService.placeBet(3001L, "127.0.0.1", request));
        assertEquals(ResultCodeEnum.MATCH_CLOSED.getCode(), ex.getCode());
    }

    @Test
    void handleResultCallback_success() {
        ResultCallbackDTO callback = buildResultCallback(2, 1, "FINISHED");

        when(matchInfoMapper.selectByIdForUpdate(MATCH_ID)).thenReturn(preMatch);

        var result = sportsbookService.handleResultCallback(callback);

        assertEquals("SUCCESS", result.getCode());
        ArgumentCaptor<MatchInfo> captor = ArgumentCaptor.forClass(MatchInfo.class);
        verify(matchInfoMapper).updateById(captor.capture());
        assertEquals(2, captor.getValue().getHomeScore());
        assertEquals(MatchStatus.FINISHED.getCode(), captor.getValue().getMatchStatus());
        verify(sportsbookMqProducer).publishResult(any());
    }

    @Test
    void handleResultCallback_duplicate() {
        preMatch.setMatchStatus(MatchStatus.FINISHED.getCode());
        preMatch.setHomeScore(2);
        preMatch.setAwayScore(1);
        ResultCallbackDTO callback = buildResultCallback(2, 1, "FINISHED");

        when(matchInfoMapper.selectByIdForUpdate(MATCH_ID)).thenReturn(preMatch);

        var result = sportsbookService.handleResultCallback(callback);

        assertEquals("SUCCESS", result.getCode());
        verify(matchInfoMapper, never()).updateById(any());
        verify(sportsbookMqProducer).publishResult(any());
    }

    @Test
    void handleResultCallback_signError() {
        ResultCallbackDTO callback = buildResultCallback(2, 1, "FINISHED");
        callback.setSign("invalid");

        BizException ex = assertThrows(BizException.class,
                () -> sportsbookService.handleResultCallback(callback));
        assertEquals(ResultCodeEnum.SIGN_VERIFY_FAILED.getCode(), ex.getCode());
    }

    @Test
    void settleByMatch_win() {
        MatchInfo finished = buildMatch(MATCH_ID, MatchStatus.FINISHED.getCode(), MatchBetStatus.CLOSED.getCode());
        finished.setHomeScore(2);
        finished.setAwayScore(0);

        BetOrder order = buildFrozenOrder();
        BetDetail detail = buildDetail(order, "HOME", "1X2");

        when(matchInfoMapper.selectById(MATCH_ID)).thenReturn(finished);
        when(betOrderMapper.selectUnsettledByMatchId(MATCH_ID)).thenReturn(List.of(order));
        when(betOrderMapper.selectByOrderNoForUpdate(order.getOrderNo())).thenReturn(order);
        when(betDetailMapper.selectByBetOrderId(order.getId())).thenReturn(List.of(detail));
        when(ledgerService.settle(any(LedgerCommand.class))).thenReturn(
                LedgerResult.builder().success(true).ledgerId(6001L).build());

        sportsbookService.settleByMatch(MATCH_ID);

        ArgumentCaptor<LedgerCommand> captor = ArgumentCaptor.forClass(LedgerCommand.class);
        verify(ledgerService).settle(captor.capture());
        assertEquals(SettleType.WIN, captor.getValue().getSettleType());
        verify(betOrderMapper).transitionToSettled(eq("BO90001"), eq(BetOrderStatus.FROZEN.getCode()),
                eq(BetOrderStatus.SETTLED.getCode()), eq(SettleResult.WIN.getCode()), any());
        verify(riskExposureService).releaseOnSettle(eq("BO90001"), eq(SettleResult.WIN.getCode()));
    }

    @Test
    void settleByMatch_lose() {
        MatchInfo finished = buildMatch(MATCH_ID, MatchStatus.FINISHED.getCode(), MatchBetStatus.CLOSED.getCode());
        finished.setHomeScore(0);
        finished.setAwayScore(1);

        BetOrder order = buildFrozenOrder();
        BetDetail detail = buildDetail(order, "HOME", "1X2");

        when(matchInfoMapper.selectById(MATCH_ID)).thenReturn(finished);
        when(betOrderMapper.selectUnsettledByMatchId(MATCH_ID)).thenReturn(List.of(order));
        when(betOrderMapper.selectByOrderNoForUpdate(order.getOrderNo())).thenReturn(order);
        when(betDetailMapper.selectByBetOrderId(order.getId())).thenReturn(List.of(detail));
        when(ledgerService.settle(any(LedgerCommand.class))).thenReturn(
                LedgerResult.builder().success(true).ledgerId(6002L).build());

        sportsbookService.settleByMatch(MATCH_ID);

        ArgumentCaptor<LedgerCommand> captor = ArgumentCaptor.forClass(LedgerCommand.class);
        verify(ledgerService).settle(captor.capture());
        assertEquals(SettleType.LOSE, captor.getValue().getSettleType());
        verify(betOrderMapper).transitionToSettled(eq("BO90001"), eq(BetOrderStatus.FROZEN.getCode()),
                eq(BetOrderStatus.SETTLED.getCode()), eq(SettleResult.LOSE.getCode()), isNull());
        verify(riskExposureService).releaseOnSettle(eq("BO90001"), eq(SettleResult.LOSE.getCode()));
    }

    @Test
    void settleByMatch_ledgerFailRollback() {
        MatchInfo finished = buildMatch(MATCH_ID, MatchStatus.FINISHED.getCode(), MatchBetStatus.CLOSED.getCode());
        finished.setHomeScore(2);
        finished.setAwayScore(0);

        BetOrder order = buildFrozenOrder();
        BetDetail detail = buildDetail(order, "HOME", "1X2");

        when(matchInfoMapper.selectById(MATCH_ID)).thenReturn(finished);
        when(betOrderMapper.selectUnsettledByMatchId(MATCH_ID)).thenReturn(List.of(order));
        when(betOrderMapper.selectByOrderNoForUpdate(order.getOrderNo())).thenReturn(order);
        when(betDetailMapper.selectByBetOrderId(order.getId())).thenReturn(List.of(detail));
        doThrow(new BizException(ResultCodeEnum.SYSTEM_BUSY))
                .when(ledgerService).settle(any(LedgerCommand.class));

        assertThrows(BizException.class, () -> sportsbookService.settleByMatch(MATCH_ID));
        verify(betOrderMapper, never()).transitionToSettled(any(), anyInt(), anyInt(), any(), any());
    }

    @Test
    void listMatches_success() {
        Page<MatchInfo> page = new Page<>(1, 10);
        page.setRecords(List.of(preMatch));
        page.setTotal(1);
        when(matchInfoMapper.selectPage(any(), any())).thenReturn(page);

        MatchQueryDTO query = new MatchQueryDTO();
        query.setPageNum(1);
        query.setPageSize(10);

        var result = sportsbookService.listMatches(query);

        assertEquals(1, result.getTotal());
        assertEquals("曼联", result.getRecords().get(0).getHomeTeam());
    }

    @Test
    void getMatchDetail_success() {
        when(matchInfoMapper.selectById(MATCH_ID)).thenReturn(preMatch);

        var result = sportsbookService.getMatchDetail(MATCH_ID);

        assertEquals(MATCH_ID, result.getMatchId());
        assertEquals(MatchStatus.NOT_STARTED.getDesc(), result.getMatchStatusDesc());
    }

    @Test
    void getMatchDetail_notFound() {
        when(matchInfoMapper.selectById(MATCH_ID)).thenReturn(null);

        BizException ex = assertThrows(BizException.class,
                () -> sportsbookService.getMatchDetail(MATCH_ID));
        assertEquals(ResultCodeEnum.PARAM_ERROR.getCode(), ex.getCode());
    }

    @Test
    void getOdds_success() {
        when(matchInfoMapper.selectById(MATCH_ID)).thenReturn(preMatch);
        when(oddsInfoMapper.selectByMatchId(MATCH_ID)).thenReturn(List.of(preMatchOdds));

        var result = sportsbookService.getOdds(MATCH_ID);

        assertEquals(1, result.size());
        assertEquals(ODDS_ID, result.get(0).getOddsId());
    }

    @Test
    void orderList_success() {
        BetOrder order = buildFrozenOrder();
        Page<BetOrder> page = new Page<>(1, 10);
        page.setRecords(List.of(order));
        page.setTotal(1);
        when(betOrderMapper.selectPage(any(), any())).thenReturn(page);

        OrderQueryDTO query = new OrderQueryDTO();
        var result = sportsbookService.listOrders(3001L, query);

        assertEquals(1, result.getTotal());
        assertEquals(order.getOrderNo(), result.getRecords().get(0).getOrderNo());
    }

    @Test
    void getOrderDetail_success() {
        BetOrder order = buildFrozenOrder();
        BetDetail detail = buildDetail(order, "HOME", "1X2");
        when(betOrderMapper.selectByOrderNo(order.getOrderNo())).thenReturn(order);
        when(betDetailMapper.selectByOrderNo(order.getOrderNo())).thenReturn(List.of(detail));
        when(matchInfoMapper.selectById(MATCH_ID)).thenReturn(preMatch);

        var result = sportsbookService.getOrderDetail(3001L, order.getOrderNo());

        assertEquals(order.getOrderNo(), result.getOrderNo());
        assertEquals(1, result.getDetails().size());
    }

    @Test
    void placeBet_live_oddsVersionChanged() {
        BetCreateDTO request = buildLiveBetRequest(liveOdds.getOdds(), 99);

        when(idempotentService.getCachedBet(3001L, null)).thenReturn(null);
        when(oddsInfoMapper.selectByIdForUpdate(2002L)).thenReturn(liveOdds);
        when(matchInfoMapper.selectById(1002L)).thenReturn(liveMatch);

        BizException ex = assertThrows(BizException.class,
                () -> sportsbookService.placeBet(3001L, "127.0.0.1", request));
        assertEquals(ResultCodeEnum.ODDS_CHANGED.getCode(), ex.getCode());
    }

    @Test
    void settleByMatch_cancelled_voidRefund() {
        MatchInfo cancelled = buildMatch(MATCH_ID, MatchStatus.CANCELLED.getCode(), MatchBetStatus.CLOSED.getCode());
        BetOrder order = buildFrozenOrder();
        BetDetail detail = buildDetail(order, "HOME", "1X2");

        when(matchInfoMapper.selectById(MATCH_ID)).thenReturn(cancelled);
        when(betOrderMapper.selectUnsettledByMatchId(MATCH_ID)).thenReturn(List.of(order));
        when(betOrderMapper.selectByOrderNoForUpdate(order.getOrderNo())).thenReturn(order);
        when(betDetailMapper.selectByBetOrderId(order.getId())).thenReturn(List.of(detail));
        when(ledgerService.settle(any(LedgerCommand.class))).thenReturn(
                LedgerResult.builder().success(true).ledgerId(6003L).build());

        sportsbookService.settleByMatch(MATCH_ID);

        ArgumentCaptor<LedgerCommand> captor = ArgumentCaptor.forClass(LedgerCommand.class);
        verify(ledgerService).settle(captor.capture());
        assertEquals(SettleType.PUSH, captor.getValue().getSettleType());
        verify(betOrderMapper).transitionToSettled(eq("BO90001"), eq(BetOrderStatus.FROZEN.getCode()),
                eq(BetOrderStatus.SETTLED.getCode()), eq(SettleResult.VOID.getCode()), isNull());
        verify(riskExposureService).releaseOnSettle(eq("BO90001"), eq(SettleResult.VOID.getCode()));
    }

    @Test
    void settleByMatch_handicapWin() {
        MatchInfo finished = buildMatch(MATCH_ID, MatchStatus.FINISHED.getCode(), MatchBetStatus.CLOSED.getCode());
        finished.setHomeScore(3);
        finished.setAwayScore(1);

        BetOrder order = buildFrozenOrder();
        BetDetail detail = buildDetail(order, "HOME", "HANDICAP");
        detail.setHandicap(new BigDecimal("-1.00"));

        when(matchInfoMapper.selectById(MATCH_ID)).thenReturn(finished);
        when(betOrderMapper.selectUnsettledByMatchId(MATCH_ID)).thenReturn(List.of(order));
        when(betOrderMapper.selectByOrderNoForUpdate(order.getOrderNo())).thenReturn(order);
        when(betDetailMapper.selectByBetOrderId(order.getId())).thenReturn(List.of(detail));
        when(ledgerService.settle(any(LedgerCommand.class))).thenReturn(
                LedgerResult.builder().success(true).ledgerId(6004L).build());

        sportsbookService.settleByMatch(MATCH_ID);

        verify(betOrderMapper).transitionToSettled(eq("BO90001"), eq(BetOrderStatus.FROZEN.getCode()),
                eq(BetOrderStatus.SETTLED.getCode()), eq(SettleResult.WIN.getCode()), any());
    }

    @Test
    void settleByMatch_overUnderLose() {
        MatchInfo finished = buildMatch(MATCH_ID, MatchStatus.FINISHED.getCode(), MatchBetStatus.CLOSED.getCode());
        finished.setHomeScore(1);
        finished.setAwayScore(1);

        BetOrder order = buildFrozenOrder();
        BetDetail detail = buildDetail(order, "OVER", "OVER_UNDER");
        detail.setHandicap(new BigDecimal("3.50"));

        when(matchInfoMapper.selectById(MATCH_ID)).thenReturn(finished);
        when(betOrderMapper.selectUnsettledByMatchId(MATCH_ID)).thenReturn(List.of(order));
        when(betOrderMapper.selectByOrderNoForUpdate(order.getOrderNo())).thenReturn(order);
        when(betDetailMapper.selectByBetOrderId(order.getId())).thenReturn(List.of(detail));
        when(ledgerService.settle(any(LedgerCommand.class))).thenReturn(
                LedgerResult.builder().success(true).ledgerId(6005L).build());

        sportsbookService.settleByMatch(MATCH_ID);

        verify(betOrderMapper).transitionToSettled(eq("BO90001"), eq(BetOrderStatus.FROZEN.getCode()),
                eq(BetOrderStatus.SETTLED.getCode()), eq(SettleResult.LOSE.getCode()), isNull());
    }

    @Test
    void handleResultCallback_matchNotFound() {
        ResultCallbackDTO callback = buildResultCallback(2, 1, "FINISHED");
        when(matchInfoMapper.selectByIdForUpdate(MATCH_ID)).thenReturn(null);

        BizException ex = assertThrows(BizException.class,
                () -> sportsbookService.handleResultCallback(callback));
        assertEquals(ResultCodeEnum.PARAM_ERROR.getCode(), ex.getCode());
    }

    @Test
    void getOrderDetail_forbiddenWhenUserMismatch() {
        BetOrder order = buildFrozenOrder();
        order.setUserId(9999L);
        when(betOrderMapper.selectByOrderNo(order.getOrderNo())).thenReturn(order);

        BizException ex = assertThrows(BizException.class,
                () -> sportsbookService.getOrderDetail(3001L, order.getOrderNo()));
        assertEquals(ResultCodeEnum.FORBIDDEN.getCode(), ex.getCode());
    }

    private BetCreateDTO buildBetRequest(String betType, BigDecimal oddsValue, Integer version) {
        BetCreateDTO request = new BetCreateDTO();
        request.setBetType(betType);
        request.setTotalStake(new BigDecimal("100.0000"));
        request.setIdempotentKey("test-idem-" + betType);
        BetSelectionDTO selection = new BetSelectionDTO();
        selection.setOddsId(ODDS_ID);
        selection.setOddsValue(oddsValue);
        selection.setOddsVersion(version);
        request.setSelections(List.of(selection));
        return request;
    }

    private BetCreateDTO buildLiveBetRequest(BigDecimal oddsValue, Integer version) {
        BetCreateDTO request = new BetCreateDTO();
        request.setBetType("LIVE");
        request.setTotalStake(new BigDecimal("100.0000"));
        request.setIdempotentKey("test-idem-live");
        BetSelectionDTO selection = new BetSelectionDTO();
        selection.setOddsId(2002L);
        selection.setOddsValue(oddsValue);
        selection.setOddsVersion(version);
        request.setSelections(List.of(selection));
        return request;
    }

    private ResultCallbackDTO buildResultCallback(int home, int away, String status) {
        ResultCallbackDTO dto = new ResultCallbackDTO();
        dto.setMatchId(MATCH_ID);
        dto.setHomeScore(home);
        dto.setAwayScore(away);
        dto.setStatus(status);
        dto.setTimestamp("1718000000");
        String content = SportsbookSignUtil.buildSignContent(
                dto.getMatchId(), dto.getHomeScore(), dto.getAwayScore(), dto.getStatus(), dto.getTimestamp());
        dto.setSign(SportsbookSignUtil.sign(API_KEY, content));
        return dto;
    }

    private MatchInfo buildMatch(Long id, int matchStatus, int betStatus) {
        MatchInfo match = new MatchInfo();
        match.setId(id);
        match.setExternalId("EXT-" + id);
        match.setSportType("FOOTBALL");
        match.setLeagueName("英超");
        match.setHomeTeam("曼联");
        match.setAwayTeam("利物浦");
        match.setHomeScore(0);
        match.setAwayScore(0);
        match.setMatchStatus(matchStatus);
        match.setBetStatus(betStatus);
        match.setStartTime(LocalDateTime.now().plusHours(2));
        return match;
    }

    private OddsInfo buildOdds(Long id, Long matchId, String betType, BigDecimal odds, int version) {
        OddsInfo oddsInfo = new OddsInfo();
        oddsInfo.setId(id);
        oddsInfo.setMatchId(matchId);
        oddsInfo.setMarketType("1X2");
        oddsInfo.setBetType(betType);
        oddsInfo.setSelection("HOME");
        oddsInfo.setOdds(odds);
        oddsInfo.setStatus(OddsStatus.OPEN.getCode());
        oddsInfo.setVersion(version);
        return oddsInfo;
    }

    private BetOrder buildFrozenOrder() {
        BetOrder order = new BetOrder();
        order.setId(20L);
        order.setOrderNo("BO90001");
        order.setUserId(3001L);
        order.setBetType("PRE_MATCH");
        order.setBetCount(1);
        order.setTotalStake(new BigDecimal("100.0000"));
        order.setTotalOdds(new BigDecimal("2.1000"));
        order.setPotentialWin(new BigDecimal("210.0000"));
        order.setStatus(BetOrderStatus.FROZEN.getCode());
        order.setFreezeLedgerId(5001L);
        order.setCreatedAt(LocalDateTime.now());
        return order;
    }

    private BetDetail buildDetail(BetOrder order, String selection, String marketType) {
        BetDetail detail = new BetDetail();
        detail.setId(30L);
        detail.setBetOrderId(order.getId());
        detail.setOrderNo(order.getOrderNo());
        detail.setMatchId(MATCH_ID);
        detail.setOddsId(ODDS_ID);
        detail.setMarketType(marketType);
        detail.setSelection(selection);
        detail.setOddsValue(new BigDecimal("2.1000"));
        detail.setOddsVersion(1);
        detail.setStake(order.getTotalStake());
        return detail;
    }
}
