package com.sportbet.sportsbook.parlay.service;

import com.sportbet.outbox.domain.enums.OutboxEventType;
import com.sportbet.outbox.service.OutboxService;
import com.sportbet.sportsbook.domain.entity.MatchInfo;
import com.sportbet.sportsbook.domain.enums.MatchStatus;
import com.sportbet.sportsbook.mapper.MatchInfoMapper;
import com.sportbet.sportsbook.parlay.domain.entity.ParlayItem;
import com.sportbet.sportsbook.parlay.domain.entity.ParlayOrder;
import com.sportbet.sportsbook.parlay.domain.enums.ParlayItemResult;
import com.sportbet.sportsbook.parlay.domain.enums.ParlayOrderStatus;
import com.sportbet.sportsbook.parlay.domain.enums.ParlaySettleStatus;
import com.sportbet.sportsbook.parlay.mapper.ParlayItemMapper;
import com.sportbet.sportsbook.parlay.mapper.ParlayOrderMapper;
import com.sportbet.sportsbook.parlay.mq.ParlayMqProducer;
import com.sportbet.sportsbook.parlay.service.impl.ParlaySettlementServiceImpl;
import com.sportbet.wallet.support.FundAuditTraceService;
import com.fasterxml.jackson.databind.ObjectMapper;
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
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ParlaySettlementServiceTest {

    private static final Long MATCH_A = 1001L;
    private static final Long MATCH_B = 1002L;

    @Mock
    private MatchInfoMapper matchInfoMapper;
    @Mock
    private ParlayOrderMapper parlayOrderMapper;
    @Mock
    private ParlayItemMapper parlayItemMapper;
    @Mock
    private OutboxService outboxService;
    @Mock
    private ParlayMqProducer parlayMqProducer;
    @Mock
    private FundAuditTraceService fundAuditTraceService;
    @Mock
    private ObjectMapper objectMapper;
    @Mock
    private com.sportbet.risk.exposure.service.RiskExposureService riskExposureService;

    @InjectMocks
    private ParlaySettlementServiceImpl parlaySettlementService;

    @BeforeEach
    void setUp() throws Exception {
        parlaySettlementService = new ParlaySettlementServiceImpl(
                matchInfoMapper, parlayOrderMapper, parlayItemMapper,
                outboxService, parlayMqProducer, fundAuditTraceService, objectMapper, riskExposureService);
        doReturn("{}").when(objectMapper).writeValueAsString(any());
        when(parlayOrderMapper.transitionToSettled(any(), any(), any(), any(), any())).thenReturn(1);
    }

    @Test
    void settleByMatch_twoLegWin_writesOutboxAndPublishesMq() {
        MatchInfo matchA = finishedMatch(MATCH_A, 2, 1);
        MatchInfo matchB = finishedMatch(MATCH_B, 1, 0);
        ParlayOrder order = acceptedOrder("PL90001", 2);
        ParlayItem legA = parlayLeg(order, 1, MATCH_A, "1X2", "HOME", "2.00");
        ParlayItem legB = parlayLeg(order, 2, MATCH_B, "1X2", "HOME", "1.50");

        when(matchInfoMapper.selectById(MATCH_A)).thenReturn(matchA);
        when(parlayItemMapper.selectUnsettledByMatchId(MATCH_A)).thenReturn(List.of(legA));
        when(parlayOrderMapper.selectByOrderNoForUpdate(order.getOrderNo())).thenReturn(order);
        when(parlayItemMapper.selectByParlayOrderId(order.getId())).thenReturn(List.of(legA, legB));
        when(matchInfoMapper.selectById(MATCH_B)).thenReturn(matchB);

        parlaySettlementService.settleByMatch(MATCH_A);

        verify(parlayOrderMapper).transitionToSettled(eq(order.getOrderNo()),
                eq(ParlayOrderStatus.ACCEPTED.getCode()),
                eq(ParlayOrderStatus.SETTLED.getCode()),
                eq(ParlaySettleStatus.WIN.getCode()),
                any());

        verify(outboxService).save(eq("PARLAY_ORDER"), eq(order.getOrderNo()),
                eq(OutboxEventType.WALLET_SETTLE), any(), eq(order.getOrderNo()));
        verify(parlayMqProducer).publishParlaySettled(any());
    }

    @Test
    void settleByMatch_partialLegPending_doesNotSettleOrder() {
        MatchInfo matchA = finishedMatch(MATCH_A, 2, 1);
        ParlayOrder order = acceptedOrder("PL90002", 2);
        ParlayItem legA = parlayLeg(order, 1, MATCH_A, "1X2", "HOME", "2.00");
        ParlayItem legB = parlayLeg(order, 2, MATCH_B, "1X2", "HOME", "1.50");
        legB.setResult(null);

        when(matchInfoMapper.selectById(MATCH_A)).thenReturn(matchA);
        when(parlayItemMapper.selectUnsettledByMatchId(MATCH_A)).thenReturn(List.of(legA));
        when(parlayOrderMapper.selectByOrderNoForUpdate(order.getOrderNo())).thenReturn(order);
        when(parlayItemMapper.selectByParlayOrderId(order.getId())).thenReturn(List.of(legA, legB));

        parlaySettlementService.settleByMatch(MATCH_A);

        verify(outboxService, org.mockito.Mockito.never()).save(any(), any(), any(), any(), any());
        org.mockito.Mockito.verify(parlayOrderMapper, org.mockito.Mockito.never()).transitionToSettled(any(), any(), any(), any(), any());
    }

    @Test
    void cancelParlayOrder_voidRefund() {
        ParlayOrder order = acceptedOrder("PL90003", 2);
        ParlayItem legA = parlayLeg(order, 1, MATCH_A, "1X2", "HOME", "2.00");
        ParlayItem legB = parlayLeg(order, 2, MATCH_B, "1X2", "HOME", "1.50");

        when(parlayOrderMapper.selectByOrderNoForUpdate(order.getOrderNo())).thenReturn(order);
        when(parlayItemMapper.selectByParlayOrderId(order.getId())).thenReturn(List.of(legA, legB));

        parlaySettlementService.cancelParlayOrder(order.getOrderNo(), "运营取消");

        verify(parlayOrderMapper).transitionToSettled(eq(order.getOrderNo()),
                eq(ParlayOrderStatus.ACCEPTED.getCode()),
                eq(ParlayOrderStatus.SETTLED.getCode()),
                eq(ParlaySettleStatus.CANCEL.getCode()),
                any());
        verify(outboxService).save(eq("PARLAY_ORDER"), eq(order.getOrderNo()),
                eq(OutboxEventType.WALLET_SETTLE), any(), eq(order.getOrderNo()));
    }

    private ParlayOrder acceptedOrder(String orderNo, int betCount) {
        ParlayOrder order = new ParlayOrder();
        order.setId(10L);
        order.setOrderNo(orderNo);
        order.setUserId(3001L);
        order.setBetCount(betCount);
        order.setStakeAmount(new BigDecimal("100.0000"));
        order.setTotalOdds(new BigDecimal("3.0000"));
        order.setPotentialWin(new BigDecimal("300.0000"));
        order.setStatus(ParlayOrderStatus.ACCEPTED.getCode());
        return order;
    }

    private ParlayItem parlayLeg(ParlayOrder order, int index, Long matchId,
                                 String marketType, String selection, String odds) {
        ParlayItem item = new ParlayItem();
        item.setId((long) index);
        item.setParlayOrderId(order.getId());
        item.setOrderNo(order.getOrderNo());
        item.setLegIndex(index);
        item.setMatchId(matchId);
        item.setMarketType(marketType);
        item.setSelection(selection);
        item.setOddsValue(new BigDecimal(odds));
        item.setResult(null);
        return item;
    }

    private MatchInfo finishedMatch(Long id, int home, int away) {
        MatchInfo match = new MatchInfo();
        match.setId(id);
        match.setMatchStatus(MatchStatus.FINISHED.getCode());
        match.setHomeScore(home);
        match.setAwayScore(away);
        return match;
    }
}
