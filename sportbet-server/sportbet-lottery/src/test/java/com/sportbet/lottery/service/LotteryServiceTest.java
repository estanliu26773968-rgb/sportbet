package com.sportbet.lottery.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sportbet.common.enums.ResultCodeEnum;
import com.sportbet.common.exception.BizException;
import com.sportbet.common.util.SnowflakeIdGenerator;
import com.sportbet.lottery.domain.dto.BetDTO;
import com.sportbet.lottery.domain.dto.ChaseCancelDTO;
import com.sportbet.lottery.domain.dto.ChaseDTO;
import com.sportbet.lottery.domain.dto.OrderQueryDTO;
import com.sportbet.lottery.domain.dto.ResultCallbackDTO;
import com.sportbet.lottery.domain.entity.LotteryChase;
import com.sportbet.lottery.domain.entity.LotteryIssue;
import com.sportbet.lottery.domain.entity.LotteryOrder;
import com.sportbet.lottery.domain.enums.ChaseStatus;
import com.sportbet.lottery.domain.enums.IssueStatus;
import com.sportbet.lottery.domain.enums.OrderStatus;
import com.sportbet.lottery.mapper.LotteryBetLineMapper;
import com.sportbet.lottery.mapper.LotteryChaseMapper;
import com.sportbet.lottery.mapper.LotteryDrawResultMapper;
import com.sportbet.lottery.mapper.LotteryIssueMapper;
import com.sportbet.lottery.mapper.LotteryOrderMapper;
import com.sportbet.lottery.mapper.LotterySettlementMapper;
import com.sportbet.lottery.mq.LotteryMqProducer;
import com.sportbet.lottery.properties.LotteryProperties;
import com.sportbet.lottery.service.impl.LotteryServiceImpl;
import com.sportbet.lottery.support.LotteryOutboxService;
import com.sportbet.lottery.util.LotterySignUtil;
import com.sportbet.risk.domain.vo.RiskEvaluateVO;
import com.sportbet.risk.service.RiskEngineService;
import com.sportbet.wallet.domain.dto.LedgerCommand;
import com.sportbet.wallet.domain.enums.LedgerBizType;
import com.sportbet.wallet.domain.enums.SettleType;
import com.sportbet.wallet.domain.vo.LedgerResult;
import com.sportbet.wallet.service.LedgerService;
import com.sportbet.wallet.support.FundAuditTraceService;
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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class LotteryServiceTest {

    private static final String API_KEY = "sportbet-lottery-result-secret";
    private static final Long USER_ID = 3001L;
    private static final String ISSUE_NO = "2026001";
    private static final String BET_NUMBERS = "01,05,12,18,25,33|08";
    private static final String DRAW_NUMBERS = "01,05,12,18,25,33|08";

    @Mock
    private LotteryIssueMapper lotteryIssueMapper;
    @Mock
    private LotteryOrderMapper lotteryOrderMapper;
    @Mock
    private LotteryBetLineMapper lotteryBetLineMapper;
    @Mock
    private LotteryDrawResultMapper lotteryDrawResultMapper;
    @Mock
    private LotteryChaseMapper lotteryChaseMapper;
    @Mock
    private LotterySettlementMapper lotterySettlementMapper;
    @Mock
    private LedgerService ledgerService;
    @Mock
    private LotteryIdempotentService idempotentService;
    @Mock
    private LotteryMqProducer lotteryMqProducer;
    @Mock
    private SnowflakeIdGenerator snowflakeIdGenerator;
    @Mock
    private LotteryOutboxService lotteryOutboxService;
    @Mock
    private RiskEngineService riskEngineService;
    @Mock
    private FundAuditTraceService fundAuditTraceService;

    private LotteryServiceImpl lotteryService;
    private LotteryProperties properties;
    private LotteryIssue openIssue;

    @BeforeEach
    void setUp() {
        properties = new LotteryProperties();
        properties.setApiKey(API_KEY);
        properties.setStopOnWin(true);

        lotteryService = new LotteryServiceImpl(
                lotteryIssueMapper, lotteryOrderMapper, lotteryBetLineMapper, lotteryDrawResultMapper,
                lotteryChaseMapper, lotterySettlementMapper, ledgerService, idempotentService,
                lotteryMqProducer, properties, snowflakeIdGenerator, lotteryOutboxService,
                riskEngineService, fundAuditTraceService);

        openIssue = buildOpenIssue();
        when(snowflakeIdGenerator.nextId()).thenReturn(90001L, 90002L, 90003L, 90004L);
        when(riskEngineService.evaluate(any())).thenAnswer(inv -> {
            RiskEvaluateVO vo = new RiskEvaluateVO();
            vo.setDecision("ALLOW");
            return vo;
        });
        when(ledgerService.settle(any(LedgerCommand.class))).thenReturn(
                LedgerResult.builder().success(true).ledgerId(6001L).ledgerNo("LG6001").build());
        when(ledgerService.unfreeze(any(LedgerCommand.class))).thenReturn(
                LedgerResult.builder().success(true).ledgerId(7001L).build());
        when(lotteryBetLineMapper.selectByOrderNo(anyString())).thenReturn(Collections.emptyList());
    }

    @Test
    void getCurrentIssue_success() {
        when(lotteryIssueMapper.selectCurrentOnSale("SSQ")).thenReturn(openIssue);
        var result = lotteryService.getCurrentIssue("SSQ");
        assertEquals(ISSUE_NO, result.getIssueNo());
    }

    @Test
    void getCurrentIssue_reactivatesLatestWhenNoneOnSale() {
        when(lotteryIssueMapper.selectCurrentOnSale("SSQ")).thenReturn(null);
        when(lotteryIssueMapper.selectLatestByType("SSQ")).thenReturn(openIssue);
        var result = lotteryService.getCurrentIssue("SSQ");
        assertEquals(ISSUE_NO, result.getIssueNo());
        verify(lotteryIssueMapper).updateById(openIssue);
    }

    @Test
    void placeBet_success() {
        BetDTO request = buildBetRequest();
        when(idempotentService.getCachedBet(USER_ID, null)).thenReturn(null);
        when(lotteryIssueMapper.selectByTypeAndIssueNoForUpdate("SSQ", ISSUE_NO)).thenReturn(openIssue);
        doAnswer(inv -> {
            LotteryOrder order = inv.getArgument(0);
            order.setId(10L);
            return 1;
        }).when(lotteryOrderMapper).insert(any(LotteryOrder.class));

        var result = lotteryService.placeBet(USER_ID, "127.0.0.1", request);

        assertNotNull(result.getOrderNo());
        assertEquals(new BigDecimal("2.0000"), result.getAmount());
        verify(lotteryOutboxService).saveWalletFreeze(anyString(), eq(10L), eq(USER_ID),
                eq(new BigDecimal("2.0000")), anyString());
        verify(ledgerService, never()).freeze(any());
    }

    @Test
    void placeBet_issueClosed() {
        BetDTO request = buildBetRequest();
        openIssue.setSaleEnd(LocalDateTime.now().minusHours(1));
        when(lotteryIssueMapper.selectByTypeAndIssueNoForUpdate("SSQ", ISSUE_NO)).thenReturn(openIssue);

        BizException ex = assertThrows(BizException.class,
                () -> lotteryService.placeBet(USER_ID, "127.0.0.1", request));
        assertEquals(ResultCodeEnum.ORDER_STATUS_ERROR.getCode(), ex.getCode());
    }

    @Test
    void placeBet_duplicateIdempotent() {
        BetDTO request = buildBetRequest();
        request.setIdempotentKey("dup-key");
        when(idempotentService.getCachedBet(USER_ID, "dup-key"))
                .thenReturn(com.sportbet.lottery.domain.vo.BetCreateVO.builder().orderNo("LO-CACHED").build());

        var result = lotteryService.placeBet(USER_ID, "127.0.0.1", request);
        assertEquals("LO-CACHED", result.getOrderNo());
        verify(lotteryOrderMapper, never()).insert(any());
    }

    @Test
    void placeChase_success() {
        ChaseDTO request = buildChaseRequest();
        when(idempotentService.getCachedChase(USER_ID, null)).thenReturn(null);
        when(lotteryIssueMapper.selectByTypeAndIssueNoForUpdate("SSQ", ISSUE_NO)).thenReturn(openIssue);
        doAnswer(inv -> 1).when(lotteryChaseMapper).insert(any(LotteryChase.class));
        doAnswer(inv -> {
            LotteryOrder order = inv.getArgument(0);
            order.setId(12L);
            return 1;
        }).when(lotteryOrderMapper).insert(any(LotteryOrder.class));

        var result = lotteryService.placeChase(USER_ID, "127.0.0.1", request);

        assertNotNull(result.getChaseNo());
        assertEquals(2, result.getRemainingPeriods());
        verify(lotteryOutboxService).saveWalletFreeze(anyString(), anyLong(), eq(USER_ID), any(), anyString());
    }

    @Test
    void cancelChase_success() {
        LotteryChase chase = buildActiveChase();
        LotteryOrder pending = buildFrozenOrder("LO-PENDING", "LC90001");
        when(lotteryChaseMapper.selectByChaseNoForUpdate("LC90001")).thenReturn(chase);
        when(lotteryOrderMapper.selectPendingByChase("LC90001")).thenReturn(List.of(pending));

        ChaseCancelDTO cancelDTO = new ChaseCancelDTO();
        cancelDTO.setChaseNo("LC90001");
        lotteryService.cancelChase(USER_ID, cancelDTO);

        verify(ledgerService).unfreeze(any(LedgerCommand.class));
        verify(lotteryChaseMapper).updateById(any(LotteryChase.class));
        assertEquals(OrderStatus.CANCELLED.getCode(), pending.getStatus());
    }

    @Test
    void settleByIssue_win() {
        LotteryOrder order = buildFrozenOrder("LO-WIN", null);
        order.setBetNumbers(DRAW_NUMBERS);
        when(lotteryIssueMapper.selectByTypeAndIssueNoForUpdate("SSQ", ISSUE_NO)).thenReturn(openIssue);
        when(lotteryOrderMapper.selectPendingByIssue("SSQ", ISSUE_NO)).thenReturn(List.of(order));
        when(lotteryOrderMapper.selectByOrderNoForUpdate("LO-WIN")).thenReturn(order);
        when(lotterySettlementMapper.selectByCallbackAndOrder(any(), any())).thenReturn(null);
        when(lotteryChaseMapper.selectActiveChases()).thenReturn(List.of());

        lotteryService.settleByIssue(ISSUE_NO, DRAW_NUMBERS, "CB-001");

        verify(ledgerService).settle(any(LedgerCommand.class));
        assertEquals(OrderStatus.SETTLED.getCode(), order.getStatus());
        verify(lotterySettlementMapper).insert(any());
    }

    @Test
    void settleByIssue_lose() {
        LotteryOrder order = buildFrozenOrder("LO-LOSE", null);
        order.setBetNumbers("02,06,13,19,26,30|09");
        when(lotteryIssueMapper.selectByTypeAndIssueNoForUpdate("SSQ", ISSUE_NO)).thenReturn(openIssue);
        when(lotteryOrderMapper.selectPendingByIssue("SSQ", ISSUE_NO)).thenReturn(List.of(order));
        when(lotteryOrderMapper.selectByOrderNoForUpdate("LO-LOSE")).thenReturn(order);
        when(lotterySettlementMapper.selectByCallbackAndOrder(any(), any())).thenReturn(null);
        when(lotteryChaseMapper.selectActiveChases()).thenReturn(List.of());

        lotteryService.settleByIssue(ISSUE_NO, DRAW_NUMBERS, "CB-002");

        verify(ledgerService).settle(any(LedgerCommand.class));
        assertEquals(OrderStatus.LOSE.getCode(), order.getStatus());
    }

    @Test
    void handleResultCallback_success() {
        ResultCallbackDTO callback = buildCallback(DRAW_NUMBERS);
        when(idempotentService.isCallbackProcessed(any())).thenReturn(false);
        when(lotteryDrawResultMapper.selectByCallbackId(any())).thenReturn(null);
        when(lotteryIssueMapper.selectByTypeAndIssueNoForUpdate("SSQ", ISSUE_NO)).thenReturn(openIssue);

        var result = lotteryService.handleResultCallback(callback);

        assertEquals("SUCCESS", result.getCode());
        verify(lotteryMqProducer).publishResult(eq(ISSUE_NO), eq(DRAW_NUMBERS), anyString());
        verify(lotteryDrawResultMapper).insert(any());
    }

    @Test
    void handleResultCallback_signError() {
        ResultCallbackDTO callback = buildCallback(DRAW_NUMBERS);
        callback.setSign("invalid");

        assertThrows(BizException.class, () -> lotteryService.handleResultCallback(callback));
    }

    private BetDTO buildBetRequest() {
        BetDTO dto = new BetDTO();
        dto.setLotteryType("SSQ");
        dto.setIssueNo(ISSUE_NO);
        dto.setBetNumbers(BET_NUMBERS);
        dto.setBetCount(1);
        dto.setMultiple(1);
        return dto;
    }

    private ChaseDTO buildChaseRequest() {
        ChaseDTO dto = new ChaseDTO();
        dto.setLotteryType("SSQ");
        dto.setIssueNo(ISSUE_NO);
        dto.setBetNumbers(BET_NUMBERS);
        dto.setBetCount(1);
        dto.setMultiple(1);
        dto.setChasePeriods(3);
        return dto;
    }

    private LotteryIssue buildOpenIssue() {
        LotteryIssue issue = new LotteryIssue();
        issue.setId(1L);
        issue.setIssueNo(ISSUE_NO);
        issue.setLotteryType("SSQ");
        issue.setSaleStart(LocalDateTime.now().minusDays(1));
        issue.setSaleEnd(LocalDateTime.now().plusDays(1));
        issue.setStatus(IssueStatus.ON_SALE.getCode());
        return issue;
    }

    private LotteryChase buildActiveChase() {
        LotteryChase chase = new LotteryChase();
        chase.setChaseNo("LC90001");
        chase.setUserId(USER_ID);
        chase.setLotteryType("SSQ");
        chase.setBetNumbers(BET_NUMBERS);
        chase.setBetCount(1);
        chase.setMultiple(1);
        chase.setAmountPerPeriod(new BigDecimal("2.0000"));
        chase.setTotalPeriods(3);
        chase.setRemainingPeriods(2);
        chase.setStopOnWin(1);
        chase.setStatus(ChaseStatus.ACTIVE.getCode());
        return chase;
    }

    private LotteryOrder buildFrozenOrder(String orderNo, String chaseNo) {
        LotteryOrder order = new LotteryOrder();
        order.setId(100L);
        order.setOrderNo(orderNo);
        order.setUserId(USER_ID);
        order.setLotteryType("SSQ");
        order.setPeriod(ISSUE_NO);
        order.setBetNumbers(BET_NUMBERS);
        order.setBetCount(1);
        order.setMultiple(1);
        order.setAmount(new BigDecimal("2.0000"));
        order.setIsChase(chaseNo != null ? 1 : 0);
        order.setChaseId(chaseNo);
        order.setStatus(OrderStatus.FROZEN.getCode());
        order.setFreezeLedgerId(5001L);
        order.setPrizeAmount(BigDecimal.ZERO);
        return order;
    }

    private ResultCallbackDTO buildCallback(String result) {
        ResultCallbackDTO dto = new ResultCallbackDTO();
        dto.setIssueNo(ISSUE_NO);
        dto.setResult(result);
        dto.setTimestamp("1718000000");
        String content = LotterySignUtil.buildSignContent(ISSUE_NO, result, dto.getTimestamp());
        dto.setSign(LotterySignUtil.sign(API_KEY, content));
        return dto;
    }
}
