package com.sportbet.sportsbook.parlay.service;

import com.sportbet.common.enums.ResultCodeEnum;
import com.sportbet.common.exception.BizException;
import com.sportbet.common.result.PageResult;
import com.sportbet.sportsbook.domain.entity.MatchInfo;
import com.sportbet.sportsbook.mapper.MatchInfoMapper;
import com.sportbet.sportsbook.parlay.domain.dto.ParlayOrderQueryDTO;
import com.sportbet.sportsbook.parlay.domain.entity.ParlayItem;
import com.sportbet.sportsbook.parlay.domain.entity.ParlayOrder;
import com.sportbet.sportsbook.parlay.domain.enums.ParlayOrderStatus;
import com.sportbet.sportsbook.parlay.domain.vo.ParlayOrderVO;
import com.sportbet.sportsbook.parlay.mapper.ParlayConfigMapper;
import com.sportbet.sportsbook.parlay.mapper.ParlayItemMapper;
import com.sportbet.sportsbook.parlay.mapper.ParlayOrderMapper;
import com.sportbet.sportsbook.parlay.service.impl.ParlayServiceImpl;
import com.sportbet.sportsbook.parlay.support.ParlayCartStore;
import com.sportbet.sportsbook.properties.SportsbookProperties;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sportbet.common.util.SnowflakeIdGenerator;
import com.sportbet.outbox.service.OutboxService;
import com.sportbet.risk.service.RiskEngineService;
import com.sportbet.risk.exposure.service.RiskExposureService;
import com.sportbet.sportsbook.mapper.OddsInfoMapper;
import com.sportbet.wallet.support.FundAuditTraceService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ParlayServiceQueryTest {

    private static final Long USER_ID = 3001L;

    @Mock
    private ParlayOrderMapper parlayOrderMapper;
    @Mock
    private ParlayItemMapper parlayItemMapper;
    @Mock
    private ParlayConfigMapper parlayConfigMapper;
    @Mock
    private OddsInfoMapper oddsInfoMapper;
    @Mock
    private MatchInfoMapper matchInfoMapper;
    @Mock
    private ParlayCartStore cartStore;
    @Mock
    private ParlayIdempotentService idempotentService;
    @Mock
    private OutboxService outboxService;
    @Mock
    private RiskEngineService riskEngineService;
    @Mock
    private RiskExposureService riskExposureService;
    @Mock
    private com.sportbet.risk.limit.service.LimitEngineService limitEngineService;
    @Mock
    private com.sportbet.wallet.service.LedgerService ledgerService;
    @Mock
    private FundAuditTraceService fundAuditTraceService;
    @Mock
    private SportsbookProperties sportsbookProperties;
    @Mock
    private SnowflakeIdGenerator snowflakeIdGenerator;
    @Mock
    private ObjectMapper objectMapper;

    @InjectMocks
    private ParlayServiceImpl parlayService;

    @BeforeEach
    void setUp() {
        parlayService = new ParlayServiceImpl(
                parlayOrderMapper, parlayItemMapper, parlayConfigMapper, oddsInfoMapper, matchInfoMapper,
                cartStore, idempotentService, outboxService, riskEngineService, riskExposureService,
                limitEngineService, ledgerService, fundAuditTraceService, sportsbookProperties, snowflakeIdGenerator, objectMapper);
    }

    @Test
    void getOrderDetail_success() {
        ParlayOrder order = buildOrder("PL90001");
        ParlayItem item = buildItem(order, 1);
        MatchInfo match = new MatchInfo();
        match.setHomeTeam("曼联");
        match.setAwayTeam("利物浦");

        when(parlayOrderMapper.selectByOrderNo("PL90001")).thenReturn(order);
        when(parlayItemMapper.selectByParlayOrderId(order.getId())).thenReturn(List.of(item));
        when(matchInfoMapper.selectById(item.getMatchId())).thenReturn(match);

        ParlayOrderVO result = parlayService.getOrderDetail(USER_ID, "PL90001");

        assertEquals("PL90001", result.getOrderNo());
        assertEquals(1, result.getItems().size());
        assertEquals("曼联", result.getItems().get(0).getHomeTeam());
    }

    @Test
    void getOrderDetail_rejectsNonParlayOrderNo() {
        BizException ex = assertThrows(BizException.class,
                () -> parlayService.getOrderDetail(USER_ID, "BO90001"));
        assertEquals(ResultCodeEnum.PARAM_ERROR.getCode(), ex.getCode());
    }

    @Test
    void getOrderDetail_forbiddenWhenUserMismatch() {
        ParlayOrder order = buildOrder("PL90002");
        order.setUserId(9999L);
        when(parlayOrderMapper.selectByOrderNo("PL90002")).thenReturn(order);

        BizException ex = assertThrows(BizException.class,
                () -> parlayService.getOrderDetail(USER_ID, "PL90002"));
        assertEquals(ResultCodeEnum.FORBIDDEN.getCode(), ex.getCode());
    }

    @Test
    void listOrders_success() {
        ParlayOrder order = buildOrder("PL90003");
        Page<ParlayOrder> page = new Page<>(1, 20);
        page.setRecords(List.of(order));
        page.setTotal(1);
        when(parlayOrderMapper.selectPage(any(), any())).thenReturn(page);

        ParlayOrderQueryDTO query = new ParlayOrderQueryDTO();
        query.setPageNum(1);
        query.setPageSize(20);

        PageResult<ParlayOrderVO> result = parlayService.listOrders(USER_ID, query);

        assertEquals(1, result.getTotal());
        assertEquals("PL90003", result.getRecords().get(0).getOrderNo());
    }

    private ParlayOrder buildOrder(String orderNo) {
        ParlayOrder order = new ParlayOrder();
        order.setId(10L);
        order.setOrderNo(orderNo);
        order.setUserId(USER_ID);
        order.setBetType("PRE_MATCH");
        order.setBetCount(2);
        order.setStakeAmount(new BigDecimal("100.0000"));
        order.setTotalOdds(new BigDecimal("3.0000"));
        order.setPotentialWin(new BigDecimal("300.0000"));
        order.setStatus(ParlayOrderStatus.ACCEPTED.getCode());
        return order;
    }

    private ParlayItem buildItem(ParlayOrder order, int legIndex) {
        ParlayItem item = new ParlayItem();
        item.setId((long) legIndex);
        item.setParlayOrderId(order.getId());
        item.setLegIndex(legIndex);
        item.setMatchId(1001L);
        item.setMarketType("1X2");
        item.setSelection("HOME");
        item.setOddsValue(new BigDecimal("2.0000"));
        return item;
    }
}
