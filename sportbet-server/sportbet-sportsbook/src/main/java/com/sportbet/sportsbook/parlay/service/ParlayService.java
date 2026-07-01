package com.sportbet.sportsbook.parlay.service;

import com.sportbet.common.result.PageResult;
import com.sportbet.sportsbook.parlay.domain.dto.ParlayAddLegDTO;
import com.sportbet.sportsbook.parlay.domain.dto.ParlayOrderQueryDTO;
import com.sportbet.sportsbook.parlay.domain.dto.ParlayPlaceDTO;
import com.sportbet.sportsbook.parlay.domain.dto.ParlayRemoveLegDTO;
import com.sportbet.sportsbook.parlay.domain.vo.ParlayOddsCalcVO;
import com.sportbet.sportsbook.parlay.domain.vo.ParlayOrderVO;
import com.sportbet.sportsbook.parlay.domain.vo.ParlayPlaceVO;
import com.sportbet.sportsbook.parlay.domain.vo.ParlaySlipVO;

import java.math.BigDecimal;

public interface ParlayService {

    ParlaySlipVO addLeg(Long userId, ParlayAddLegDTO request);

    ParlaySlipVO removeLeg(Long userId, ParlayRemoveLegDTO request);

    ParlayOddsCalcVO calculateOdds(Long userId, BigDecimal stakeAmount);

    ParlaySlipVO getSlip(Long userId);

    ParlayPlaceVO placeParlayBet(Long userId, String clientIp, ParlayPlaceDTO request);

    ParlayOrderVO getOrderDetail(Long userId, String orderNo);

    PageResult<ParlayOrderVO> listOrders(Long userId, ParlayOrderQueryDTO query);
}
