package com.sportbet.casino.roulette.service;

import com.sportbet.casino.roulette.domain.dto.RlBetItemDTO;
import com.sportbet.casino.roulette.domain.dto.RlPlaceDTO;
import com.sportbet.casino.roulette.domain.entity.RouletteOrder;
import com.sportbet.casino.roulette.domain.enums.RlOrderStatus;
import com.sportbet.casino.roulette.domain.vo.RlSpinResultVO;
import com.sportbet.casino.roulette.engine.RouletteBetValidator;
import com.sportbet.casino.roulette.engine.RoulettePayoutEngine;
import com.sportbet.casino.roulette.engine.RouletteRngEngine;
import com.sportbet.casino.roulette.mapper.RouletteBetItemMapper;
import com.sportbet.casino.roulette.mapper.RouletteOrderMapper;
import com.sportbet.casino.roulette.mapper.RouletteSpinResultMapper;
import com.sportbet.casino.roulette.mq.RouletteMqProducer;
import com.sportbet.casino.roulette.properties.RouletteProperties;
import com.sportbet.casino.roulette.service.impl.RouletteServiceImpl;
import com.sportbet.casino.support.CasinoOutboxService;
import com.sportbet.common.util.SnowflakeIdGenerator;
import com.sportbet.outbox.service.OutboxService;
import com.sportbet.risk.domain.enums.RiskDecisionEnum;
import com.sportbet.risk.domain.vo.RiskEvaluateVO;
import com.sportbet.risk.service.RiskEngineService;
import com.sportbet.wallet.support.FundAuditTraceService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class RouletteServiceTest {

    private static final Long USER_ID = 20001L;

    @Mock private RouletteOrderMapper orderMapper;
    @Mock private RouletteBetItemMapper betItemMapper;
    @Mock private RouletteSpinResultMapper spinResultMapper;
    @Mock private RouletteIdempotentService idempotentService;
    @Mock private OutboxService outboxService;
    @Mock private RouletteMqProducer mqProducer;
    @Mock private RiskEngineService riskEngineService;
    @Mock private FundAuditTraceService fundAuditTraceService;
    @Mock private SnowflakeIdGenerator snowflakeIdGenerator;
    @Mock private StringRedisTemplate stringRedisTemplate;
    @Mock private ValueOperations<String, String> valueOperations;

    @InjectMocks
    private RouletteServiceImpl rouletteService;

    private RouletteSettlementFacade settlementFacade;

    @BeforeEach
    void setUp() {
        RouletteProperties properties = new RouletteProperties();
        properties.setDebugMode(true);

        RouletteRngEngine rngEngine = new RouletteRngEngine();
        RoulettePayoutEngine payoutEngine = new RoulettePayoutEngine();
        RouletteBetValidator betValidator = new RouletteBetValidator(properties);
        CasinoOutboxService casinoOutboxService = new CasinoOutboxService(outboxService, new com.fasterxml.jackson.databind.ObjectMapper());
        settlementFacade = new RouletteSettlementFacade(casinoOutboxService, mqProducer);

        rouletteService = new RouletteServiceImpl(
                orderMapper, betItemMapper, spinResultMapper,
                rngEngine, payoutEngine, betValidator, properties,
                idempotentService, settlementFacade, riskEngineService,
                fundAuditTraceService, snowflakeIdGenerator, stringRedisTemplate);

        when(snowflakeIdGenerator.nextId()).thenReturn(8001L, 8002L, 8003L, 8004L);
        when(stringRedisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.setIfAbsent(anyString(), anyString(), any())).thenReturn(true);

        RiskEvaluateVO allow = new RiskEvaluateVO();
        allow.setDecision(RiskDecisionEnum.ALLOW.name());
        when(riskEngineService.evaluate(any())).thenReturn(allow);

        doAnswer(inv -> {
            RouletteOrder order = inv.getArgument(0);
            order.setId(8001L);
            return 1;
        }).when(orderMapper).insert(any(RouletteOrder.class));
    }

    @Test
    void placeShouldCreateSettledOrder() {
        RlBetItemDTO bet = new RlBetItemDTO();
        bet.setBetType("RED");
        bet.setAmount(new BigDecimal("50"));
        RlPlaceDTO request = new RlPlaceDTO();
        request.setTableId(72001L);
        request.setBets(List.of(bet));
        request.setDebugSeed(100L);
        request.setIdempotentKey("rl-place-1");

        RlSpinResultVO result = rouletteService.place(USER_ID, "127.0.0.1", request);

        assertNotNull(result.getOrderNo());
        assertEquals(RlOrderStatus.SETTLED.getCode(), result.getStatus());
        assertNotNull(result.getSpinResult());
        assertEquals(new BigDecimal("50.0000"), result.getTotalBet());

        ArgumentCaptor<RouletteOrder> orderCaptor = ArgumentCaptor.forClass(RouletteOrder.class);
        verify(orderMapper).insert(orderCaptor.capture());
        assertEquals(RlOrderStatus.SETTLED.getCode(), orderCaptor.getValue().getStatus());
        assertEquals(100L, orderCaptor.getValue().getDebugSeed());

        verify(outboxService).save(
                eq("ROULETTE_ORDER"), anyString(), eq(com.sportbet.outbox.domain.enums.OutboxEventType.WALLET_FREEZE),
                anyString(), anyString());
        verify(outboxService).save(
                eq("ROULETTE_ORDER"), anyString(), eq(com.sportbet.outbox.domain.enums.OutboxEventType.WALLET_SETTLE),
                anyString(), anyString());
        verify(mqProducer).publishSpinCreated(any());
        verify(mqProducer).publishSpinSettled(any());
    }

    @Test
    void placeWithDebugSeedShouldBeReproducible() {
        RlPlaceDTO first = buildStraightBet(17, new BigDecimal("10"));
        first.setDebugSeed(100L);
        first.setIdempotentKey("seed-a");

        RlPlaceDTO second = buildStraightBet(17, new BigDecimal("10"));
        second.setDebugSeed(100L);
        second.setIdempotentKey("seed-b");

        RlSpinResultVO r1 = rouletteService.place(USER_ID, "127.0.0.1", first);
        RlSpinResultVO r2 = rouletteService.place(USER_ID, "127.0.0.1", second);

        assertEquals(r1.getSpinResult(), r2.getSpinResult());
    }

    @Test
    void placeMultiBetShouldSumPayout() {
        RlBetItemDTO red = new RlBetItemDTO();
        red.setBetType("RED");
        red.setAmount(new BigDecimal("50"));

        RlBetItemDTO straight = new RlBetItemDTO();
        straight.setBetType("STRAIGHT");
        straight.setNumber(17);
        straight.setAmount(new BigDecimal("10"));

        RlPlaceDTO request = new RlPlaceDTO();
        request.setTableId(72001L);
        request.setDebugSeed(100L);
        request.setBets(Arrays.asList(red, straight));
        request.setIdempotentKey("multi-1");

        RlSpinResultVO result = rouletteService.place(USER_ID, "127.0.0.1", request);

        assertEquals(new BigDecimal("60.0000"), result.getTotalBet());
        assertEquals(2, result.getBetHits().size());
    }

    @Test
    void placeShouldReturnCachedOnIdempotentHit() {
        RlPlaceDTO request = new RlPlaceDTO();
        request.setIdempotentKey("dup");
        RlSpinResultVO cached = RlSpinResultVO.builder().orderNo("RL999").status("SETTLED").build();
        when(idempotentService.getCached(USER_ID, "dup")).thenReturn(cached);

        RlSpinResultVO result = rouletteService.place(USER_ID, "127.0.0.1", request);

        assertEquals("RL999", result.getOrderNo());
        verify(orderMapper, never()).insert(any());
    }

    private RlPlaceDTO buildStraightBet(int number, BigDecimal amount) {
        RlBetItemDTO bet = new RlBetItemDTO();
        bet.setBetType("STRAIGHT");
        bet.setNumber(number);
        bet.setAmount(amount);

        RlPlaceDTO request = new RlPlaceDTO();
        request.setTableId(72001L);
        request.setBets(List.of(bet));
        return request;
    }
}
