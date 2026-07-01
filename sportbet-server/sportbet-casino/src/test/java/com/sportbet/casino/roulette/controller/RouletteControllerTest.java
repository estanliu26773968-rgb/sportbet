package com.sportbet.casino.roulette.controller;

import com.sportbet.casino.roulette.domain.dto.RlBetItemDTO;
import com.sportbet.casino.roulette.domain.dto.RlPlaceDTO;
import com.sportbet.casino.roulette.domain.vo.RlSpinResultVO;
import com.sportbet.casino.roulette.service.RouletteService;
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
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RouletteControllerTest {

    private static final Long USER_ID = 5001L;

    @Mock
    private RouletteService rouletteService;

    private RouletteController rouletteController;

    @BeforeEach
    void setUp() {
        rouletteController = new RouletteController(rouletteService);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(String.valueOf(USER_ID), null));
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void placeDelegatesToService() {
        RlBetItemDTO bet = new RlBetItemDTO();
        bet.setBetType("RED");
        bet.setAmount(new BigDecimal("50"));

        RlPlaceDTO request = new RlPlaceDTO();
        request.setTableId(72001L);
        request.setBets(List.of(bet));
        request.setIdempotentKey("rl-idem-1");

        RlSpinResultVO spin = RlSpinResultVO.builder()
                .orderNo("RL2001")
                .status("SETTLED")
                .totalBet(new BigDecimal("50"))
                .build();
        when(rouletteService.place(eq(USER_ID), eq("127.0.0.1"), eq(request))).thenReturn(spin);

        HttpServletRequest httpRequest = mock(HttpServletRequest.class);
        when(httpRequest.getHeader("X-Forwarded-For")).thenReturn(null);
        when(httpRequest.getRemoteAddr()).thenReturn("127.0.0.1");

        Result<RlSpinResultVO> result = rouletteController.place(request, httpRequest);

        assertNotNull(result.getData());
        assertEquals("RL2001", result.getData().getOrderNo());
        verify(rouletteService).place(USER_ID, "127.0.0.1", request);
    }

    @Test
    void resultDelegatesToService() {
        RlSpinResultVO spin = RlSpinResultVO.builder()
                .orderNo("RL2001")
                .status("SETTLED")
                .spinResult(17)
                .build();
        when(rouletteService.getResult(USER_ID, "RL2001")).thenReturn(spin);

        Result<RlSpinResultVO> result = rouletteController.result("RL2001");

        assertEquals(17, result.getData().getSpinResult());
        verify(rouletteService).getResult(USER_ID, "RL2001");
    }
}
