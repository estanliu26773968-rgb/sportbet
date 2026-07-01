package com.sportbet.casino.support;

import com.sportbet.casino.roulette.domain.dto.RlBetItemDTO;
import com.sportbet.casino.roulette.domain.dto.RlPlaceDTO;
import com.sportbet.casino.roulette.domain.vo.RlSpinResultVO;
import com.sportbet.casino.roulette.engine.RouletteBetValidator;
import com.sportbet.casino.roulette.engine.RoulettePayoutEngine;
import com.sportbet.casino.roulette.engine.RouletteRngEngine;
import com.sportbet.casino.roulette.mapper.RouletteBetItemMapper;
import com.sportbet.casino.roulette.mapper.RouletteOrderMapper;
import com.sportbet.casino.roulette.mapper.RouletteSpinResultMapper;
import com.sportbet.casino.roulette.mq.RouletteMqProducer;
import com.sportbet.casino.roulette.properties.RouletteProperties;
import com.sportbet.casino.roulette.service.RouletteIdempotentService;
import com.sportbet.casino.roulette.service.RouletteSettlementFacade;
import com.sportbet.casino.roulette.service.impl.RouletteServiceImpl;
import com.sportbet.common.util.SnowflakeIdGenerator;
import com.sportbet.risk.domain.enums.RiskDecisionEnum;
import com.sportbet.risk.domain.vo.RiskEvaluateVO;
import com.sportbet.risk.service.RiskEngineService;
import com.sportbet.outbox.service.OutboxService;
import com.sportbet.wallet.support.FundAuditTraceService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class LedgerConsistencyTest {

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
    private RouletteServiceImpl rouletteService;

    @BeforeEach
    void setUp() {
        RouletteProperties properties = new RouletteProperties();
        properties.setDebugMode(true);
        CasinoOutboxService casinoOutboxService = new CasinoOutboxService(outboxService, new com.fasterxml.jackson.databind.ObjectMapper());
        RouletteSettlementFacade facade = new RouletteSettlementFacade(casinoOutboxService, mqProducer);

        rouletteService = new RouletteServiceImpl(
                orderMapper, betItemMapper, spinResultMapper,
                new RouletteRngEngine(), new RoulettePayoutEngine(),
                new RouletteBetValidator(properties), properties,
                idempotentService, facade, riskEngineService,
                fundAuditTraceService, snowflakeIdGenerator, stringRedisTemplate);

        when(snowflakeIdGenerator.nextId()).thenReturn(7001L, 7002L, 7003L);
        when(stringRedisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.setIfAbsent(anyString(), anyString(), any())).thenReturn(true);
        RiskEvaluateVO allow = new RiskEvaluateVO();
        allow.setDecision(RiskDecisionEnum.ALLOW.name());
        when(riskEngineService.evaluate(any())).thenReturn(allow);
        when(orderMapper.insert(any())).thenReturn(1);
    }

    @Test
    void placeShouldNotCallLedgerDirectlyAndOutboxAmountsMatchOrder() throws Exception {
        RlBetItemDTO bet = new RlBetItemDTO();
        bet.setBetType("STRAIGHT");
        bet.setNumber(17);
        bet.setAmount(new BigDecimal("10"));

        RlPlaceDTO request = new RlPlaceDTO();
        request.setTableId(72001L);
        request.setDebugSeed(100L);
        request.setBets(List.of(bet));

        RlSpinResultVO result = rouletteService.place(3001L, "127.0.0.1", request);

        verify(outboxService, org.mockito.Mockito.times(2)).save(anyString(), anyString(), any(), anyString(), anyString());

        com.fasterxml.jackson.databind.ObjectMapper mapper = new com.fasterxml.jackson.databind.ObjectMapper();
        org.mockito.ArgumentCaptor<String> payloadCaptor = org.mockito.ArgumentCaptor.forClass(String.class);
        verify(outboxService, org.mockito.Mockito.atLeastOnce()).save(
                anyString(), anyString(),
                eq(com.sportbet.outbox.domain.enums.OutboxEventType.WALLET_FREEZE),
                payloadCaptor.capture(), anyString());
        com.sportbet.wallet.mq.WalletLedgerMessage freezeMsg =
                mapper.readValue(payloadCaptor.getAllValues().get(0), com.sportbet.wallet.mq.WalletLedgerMessage.class);
        assertEquals(0, result.getTotalBet().compareTo(freezeMsg.getAmount()));

        payloadCaptor = org.mockito.ArgumentCaptor.forClass(String.class);
        verify(outboxService).save(
                anyString(), anyString(),
                eq(com.sportbet.outbox.domain.enums.OutboxEventType.WALLET_SETTLE),
                payloadCaptor.capture(), anyString());
        com.sportbet.wallet.mq.WalletLedgerMessage settleMsg =
                mapper.readValue(payloadCaptor.getValue(), com.sportbet.wallet.mq.WalletLedgerMessage.class);
        assertEquals(0, result.getTotalBet().compareTo(settleMsg.getAmount()));
        assertEquals(0, result.getTotalPayout().compareTo(settleMsg.getWinAmount()));
    }
}
