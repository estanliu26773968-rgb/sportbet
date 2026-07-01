package com.sportbet.casino.blackjack.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sportbet.casino.blackjack.domain.dto.BjActionDTO;
import com.sportbet.casino.blackjack.domain.dto.BjStartDTO;
import com.sportbet.casino.blackjack.domain.entity.BlackjackOrder;
import com.sportbet.casino.blackjack.domain.enums.BjOrderStatus;
import com.sportbet.casino.blackjack.domain.vo.BjGameStateVO;
import com.sportbet.casino.blackjack.engine.BlackjackBetValidator;
import com.sportbet.casino.blackjack.engine.BlackjackRulesEngine;
import com.sportbet.casino.blackjack.engine.BlackjackSettlementEngine;
import com.sportbet.casino.blackjack.mapper.BlackjackActionLogMapper;
import com.sportbet.casino.blackjack.mapper.BlackjackHandMapper;
import com.sportbet.casino.blackjack.mapper.BlackjackOrderMapper;
import com.sportbet.casino.blackjack.mq.BlackjackMqProducer;
import com.sportbet.casino.blackjack.properties.BlackjackProperties;
import com.sportbet.casino.blackjack.service.impl.BlackjackServiceImpl;
import com.sportbet.casino.support.CasinoOutboxService;
import com.sportbet.common.enums.ResultCodeEnum;
import com.sportbet.common.exception.BizException;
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
import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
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
class BlackjackServiceTest {

    private static final Long USER_ID = 10001L;

    @Mock private BlackjackOrderMapper orderMapper;
    @Mock private BlackjackHandMapper handMapper;
    @Mock private BlackjackActionLogMapper actionLogMapper;
    @Mock private BlackjackIdempotentService idempotentService;
    @Mock private OutboxService outboxService;
    @Mock private BlackjackMqProducer mqProducer;
    @Mock private RiskEngineService riskEngineService;
    @Mock private FundAuditTraceService fundAuditTraceService;
    @Mock private SnowflakeIdGenerator snowflakeIdGenerator;
    @Mock private StringRedisTemplate stringRedisTemplate;
    @Mock private ValueOperations<String, String> valueOperations;

    @InjectMocks
    private BlackjackServiceImpl blackjackService;

    private BlackjackProperties properties;
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        properties = new BlackjackProperties();
        properties.setDebugMode(true);
        objectMapper = new ObjectMapper();

        BlackjackRulesEngine rulesEngine = new BlackjackRulesEngine();
        BlackjackSettlementEngine settlementEngine = new BlackjackSettlementEngine(properties);
        BlackjackBetValidator betValidator = new BlackjackBetValidator(properties);
        BlackjackStateMachine stateMachine = new BlackjackStateMachine(rulesEngine);

        CasinoOutboxService casinoOutboxService = new CasinoOutboxService(outboxService, objectMapper);
        blackjackService = new BlackjackServiceImpl(
                orderMapper, handMapper, actionLogMapper,
                rulesEngine, settlementEngine, betValidator, properties, stateMachine,
                idempotentService, casinoOutboxService, mqProducer,
                riskEngineService, fundAuditTraceService, snowflakeIdGenerator,
                stringRedisTemplate, objectMapper);

        when(snowflakeIdGenerator.nextId()).thenReturn(9001L, 9002L, 9003L, 9004L, 9005L);
        when(stringRedisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.setIfAbsent(anyString(), anyString(), any())).thenReturn(true);
        when(handMapper.selectByOrderNo(anyString())).thenReturn(Collections.emptyList());

        RiskEvaluateVO allow = new RiskEvaluateVO();
        allow.setDecision(RiskDecisionEnum.ALLOW.name());
        when(riskEngineService.evaluate(any())).thenReturn(allow);

        doAnswer(inv -> {
            BlackjackOrder order = inv.getArgument(0);
            order.setId(9001L);
            return 1;
        }).when(orderMapper).insert(any(BlackjackOrder.class));
    }

    @Test
    void startShouldCreatePendingThenPlaying() {
        BjStartDTO request = new BjStartDTO();
        request.setTableId(71001L);
        request.setBetAmount(new BigDecimal("100"));
        request.setDebugSeed(42L);
        request.setIdempotentKey("bj-start-1");

        BjGameStateVO result = blackjackService.start(USER_ID, "127.0.0.1", request);

        assertNotNull(result.getOrderNo());
        assertEquals(BjOrderStatus.PLAYING.getCode(), result.getStatus());

        verify(orderMapper).insert(any(BlackjackOrder.class));
        verify(orderMapper, org.mockito.Mockito.atLeastOnce()).updateById(any(BlackjackOrder.class));

        verify(outboxService).save(
                eq("BLACKJACK_ORDER"), anyString(), eq(com.sportbet.outbox.domain.enums.OutboxEventType.WALLET_FREEZE),
                anyString(), anyString());
        verify(mqProducer).publishGameCreated(any());
        verify(idempotentService).cacheStart(eq(USER_ID), eq("bj-start-1"), any());
    }

    @Test
    void startShouldReturnCachedOnIdempotentHit() {
        BjStartDTO request = new BjStartDTO();
        request.setIdempotentKey("dup-key");
        BjGameStateVO cached = BjGameStateVO.builder().orderNo("BJ999").status("PLAYING").build();
        when(idempotentService.getCachedStart(USER_ID, "dup-key")).thenReturn(cached);

        BjGameStateVO result = blackjackService.start(USER_ID, "127.0.0.1", request);

        assertEquals("BJ999", result.getOrderNo());
        verify(orderMapper, never()).insert(any());
        verify(outboxService, never()).save(any(), any(), any(), any(), any());
    }

    @Test
    void startShouldRejectRiskBlock() {
        RiskEvaluateVO blocked = new RiskEvaluateVO();
        blocked.setDecision(RiskDecisionEnum.BLOCK.name());
        blocked.setMessage("风控拦截");
        when(riskEngineService.evaluate(any())).thenReturn(blocked);

        BjStartDTO request = new BjStartDTO();
        request.setBetAmount(new BigDecimal("100"));

        BizException ex = assertThrows(BizException.class,
                () -> blackjackService.start(USER_ID, "127.0.0.1", request));
        assertEquals(ResultCodeEnum.ACCOUNT_FROZEN.getCode(), ex.getCode());
        verify(orderMapper, never()).insert(any());
    }

    @Test
    void actionHitShouldPersistAndStayPlaying() {
        BlackjackOrder order = buildPlayingOrder();
        when(orderMapper.selectByOrderNoForUpdate("BJ9001")).thenReturn(order);
        when(orderMapper.selectByOrderNo("BJ9001")).thenReturn(order);

        BjActionDTO request = new BjActionDTO();
        request.setOrderNo("BJ9001");
        request.setAction("HIT");
        request.setIdempotentKey("hit-1");

        BjGameStateVO result = blackjackService.action(USER_ID, request);

        assertEquals("BJ9001", result.getOrderNo());
        verify(actionLogMapper).insert(any());
        verify(orderMapper, org.mockito.Mockito.atLeastOnce()).updateById(any(BlackjackOrder.class));
    }

    @Test
    void actionShouldReturnCachedOnIdempotentHit() {
        BjActionDTO request = new BjActionDTO();
        request.setOrderNo("BJ9001");
        request.setAction("STAND");
        request.setIdempotentKey("stand-dup");
        BjGameStateVO cached = BjGameStateVO.builder().orderNo("BJ9001").status("PLAYING").build();
        when(idempotentService.getCachedAction(USER_ID, "BJ9001", "stand-dup")).thenReturn(cached);

        BjGameStateVO result = blackjackService.action(USER_ID, request);

        assertEquals("BJ9001", result.getOrderNo());
        verify(orderMapper, never()).selectByOrderNoForUpdate(anyString());
    }

    private BlackjackOrder buildPlayingOrder() {
        BlackjackOrder order = new BlackjackOrder();
        order.setId(9001L);
        order.setOrderNo("BJ9001");
        order.setUserId(USER_ID);
        order.setTableId(71001L);
        order.setBetAmount(new BigDecimal("100"));
        order.setEffectiveBet(new BigDecimal("100"));
        order.setStatus(BjOrderStatus.PLAYING.getCode());
        order.setGameStateJson("""
                {
                  "remainingCards": ["5H","9H","6D","9D","TH","2C"],
                  "playerHand": {"cards":[{"rank":"T","suit":"S"},{"rank":"9","suit":"H"}],"stood":false,"doubled":false},
                  "dealerHand": {"cards":[{"rank":"9","suit":"S"},{"rank":"8","suit":"D"}],"stood":false,"doubled":false},
                  "dealerHoleRevealed": false
                }
                """);
        return order;
    }
}
