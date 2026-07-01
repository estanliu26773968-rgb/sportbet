package com.sportbet.sportsbook.parlay.controller;

import com.sportbet.common.result.Result;
import com.sportbet.sportsbook.parlay.domain.dto.ParlayCancelDTO;
import com.sportbet.sportsbook.parlay.domain.dto.ParlayPlaceDTO;
import com.sportbet.sportsbook.parlay.domain.vo.ParlayOrderVO;
import com.sportbet.sportsbook.parlay.domain.vo.ParlayPlaceVO;
import com.sportbet.sportsbook.parlay.service.ParlayService;
import com.sportbet.sportsbook.parlay.service.ParlaySettlementService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import jakarta.servlet.http.HttpServletRequest;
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
class ParlayControllerTest {

    private static final Long USER_ID = 3001L;

    @Mock
    private ParlayService parlayService;
    @Mock
    private ParlaySettlementService parlaySettlementService;

    private ParlayController parlayController;

    @BeforeEach
    void setUp() {
        parlayController = new ParlayController(parlayService, parlaySettlementService);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(String.valueOf(USER_ID), null));
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void place_delegatesToParlayService() {
        ParlayPlaceDTO request = new ParlayPlaceDTO();
        request.setBetType("PRE_MATCH");
        request.setStakeAmount(new BigDecimal("100"));
        request.setIdempotentKey("IDEM-001");

        ParlayPlaceVO placeVO = ParlayPlaceVO.builder()
                .orderNo("PL123")
                .status("PENDING")
                .build();
        when(parlayService.placeParlayBet(eq(USER_ID), eq("127.0.0.1"), eq(request))).thenReturn(placeVO);

        HttpServletRequest httpRequest = mock(HttpServletRequest.class);
        when(httpRequest.getHeader("X-Forwarded-For")).thenReturn(null);
        when(httpRequest.getRemoteAddr()).thenReturn("127.0.0.1");

        Result<ParlayPlaceVO> result = parlayController.place(request, httpRequest);

        assertNotNull(result.getData());
        assertEquals("PL123", result.getData().getOrderNo());
        verify(parlayService).placeParlayBet(USER_ID, "127.0.0.1", request);
    }

    @Test
    void cancel_delegatesToSettlementService() {
        ParlayCancelDTO request = new ParlayCancelDTO();
        request.setOrderNo("PL90001");
        request.setReason("用户取消");

        ParlayOrderVO settled = ParlayOrderVO.builder()
                .orderNo("PL90001")
                .status("SETTLED")
                .settleStatus("CANCEL")
                .build();
        when(parlayService.getOrderDetail(USER_ID, "PL90001")).thenReturn(settled);

        Result<ParlayOrderVO> result = parlayController.cancel(request);

        verify(parlaySettlementService).cancelParlayOrder("PL90001", "用户取消");
        assertEquals("CANCEL", result.getData().getSettleStatus());
    }
}
