package com.sportbet.casino.support;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sportbet.outbox.domain.enums.OutboxEventType;
import com.sportbet.outbox.service.OutboxService;
import com.sportbet.wallet.domain.enums.SettleType;
import com.sportbet.wallet.mq.WalletLedgerMessage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class CasinoOutboxTest {

    @Mock
    private OutboxService outboxService;

    private CasinoOutboxService casinoOutboxService;
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();
        casinoOutboxService = new CasinoOutboxService(outboxService, objectMapper);
    }

    @Test
    void saveWalletFreezeShouldWriteOutbox() throws Exception {
        casinoOutboxService.saveWalletFreeze(
                "BLACKJACK_ORDER", "BJ1001", 1001L, 3001L,
                new BigDecimal("100"), "BLACKJACK", "BJ1001");

        ArgumentCaptor<String> payloadCaptor = ArgumentCaptor.forClass(String.class);
        verify(outboxService).save(
                eq("BLACKJACK_ORDER"), eq("BJ1001"),
                eq(OutboxEventType.WALLET_FREEZE), payloadCaptor.capture(), eq("BJ1001"));

        WalletLedgerMessage msg = objectMapper.readValue(payloadCaptor.getValue(), WalletLedgerMessage.class);
        assertEquals("FREEZE", msg.getOperation());
        assertEquals("BLACKJACK:FREEZE:BJ1001", msg.getIdempotentKey());
        assertEquals(new BigDecimal("100"), msg.getAmount());
        assertNotNull(msg.getBizType());
    }

    @Test
    void saveWalletSettleShouldWriteOutbox() throws Exception {
        casinoOutboxService.saveWalletSettle(
                "ROULETTE_ORDER", "RL2001", 2001L, 3001L,
                new BigDecimal("50"), new BigDecimal("360"),
                SettleType.WIN, "ROULETTE", "RL2001");

        ArgumentCaptor<String> payloadCaptor = ArgumentCaptor.forClass(String.class);
        verify(outboxService).save(
                eq("ROULETTE_ORDER"), eq("RL2001"),
                eq(OutboxEventType.WALLET_SETTLE), payloadCaptor.capture(), eq("RL2001"));

        WalletLedgerMessage msg = objectMapper.readValue(payloadCaptor.getValue(), WalletLedgerMessage.class);
        assertEquals("SETTLE", msg.getOperation());
        assertEquals("ROULETTE:SETTLE:RL2001", msg.getIdempotentKey());
        assertEquals(new BigDecimal("360"), msg.getWinAmount());
    }
}
