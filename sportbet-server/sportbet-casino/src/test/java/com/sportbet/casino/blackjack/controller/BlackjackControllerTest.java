package com.sportbet.casino.blackjack.controller;

import com.sportbet.casino.blackjack.domain.dto.BjActionDTO;
import com.sportbet.casino.blackjack.domain.dto.BjStartDTO;
import com.sportbet.casino.blackjack.domain.vo.BjGameStateVO;
import com.sportbet.casino.blackjack.domain.vo.BjSettlementVO;
import com.sportbet.casino.blackjack.service.BlackjackService;
import com.sportbet.common.result.Result;
import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BlackjackControllerTest {

    private static final Long USER_ID = 4001L;

    @Mock
    private BlackjackService blackjackService;

    private BlackjackController blackjackController;

    @BeforeEach
    void setUp() {
        blackjackController = new BlackjackController(blackjackService);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(String.valueOf(USER_ID), null));
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void startDelegatesToService() {
        BjStartDTO request = new BjStartDTO();
        request.setTableId(71001L);
        request.setBetAmount(new BigDecimal("100"));
        request.setIdempotentKey("bj-idem-1");

        BjGameStateVO state = BjGameStateVO.builder().orderNo("BJ1001").status("PLAYING").build();
        when(blackjackService.start(eq(USER_ID), eq("127.0.0.1"), eq(request))).thenReturn(state);

        HttpServletRequest httpRequest = mock(HttpServletRequest.class);
        when(httpRequest.getHeader("X-Forwarded-For")).thenReturn(null);
        when(httpRequest.getRemoteAddr()).thenReturn("127.0.0.1");

        Result<BjGameStateVO> result = blackjackController.start(request, httpRequest);

        assertNotNull(result.getData());
        assertEquals("BJ1001", result.getData().getOrderNo());
        verify(blackjackService).start(USER_ID, "127.0.0.1", request);
    }

    @Test
    void actionDelegatesToService() {
        BjActionDTO request = new BjActionDTO();
        request.setOrderNo("BJ1001");
        request.setAction("STAND");

        BjGameStateVO state = BjGameStateVO.builder().orderNo("BJ1001").status("SETTLED").build();
        when(blackjackService.action(USER_ID, request)).thenReturn(state);

        Result<BjGameStateVO> result = blackjackController.action(request);

        assertEquals("SETTLED", result.getData().getStatus());
        verify(blackjackService).action(USER_ID, request);
    }

    @Test
    void resultDelegatesToService() {
        BjSettlementVO settlement = BjSettlementVO.builder()
                .orderNo("BJ1001")
                .settleStatus("WIN")
                .payoutAmount(new BigDecimal("200"))
                .build();
        when(blackjackService.getResult(USER_ID, "BJ1001")).thenReturn(settlement);

        Result<BjSettlementVO> result = blackjackController.result("BJ1001");

        assertEquals("WIN", result.getData().getSettleStatus());
        verify(blackjackService).getResult(USER_ID, "BJ1001");
    }
}
