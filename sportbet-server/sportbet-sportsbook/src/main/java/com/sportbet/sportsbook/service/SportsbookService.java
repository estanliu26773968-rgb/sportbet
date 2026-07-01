package com.sportbet.sportsbook.service;

import com.sportbet.common.result.PageResult;
import com.sportbet.sportsbook.domain.dto.BetCreateDTO;
import com.sportbet.sportsbook.domain.dto.MatchQueryDTO;
import com.sportbet.sportsbook.domain.dto.OrderQueryDTO;
import com.sportbet.sportsbook.domain.dto.ResultCallbackDTO;
import com.sportbet.sportsbook.domain.vo.BetCreateVO;
import com.sportbet.sportsbook.domain.vo.BetOrderVO;
import com.sportbet.sportsbook.domain.vo.MatchVO;
import com.sportbet.sportsbook.domain.vo.OddsVO;
import com.sportbet.sportsbook.domain.vo.ResultCallbackVO;

import java.util.List;

public interface SportsbookService {

    PageResult<MatchVO> listMatches(MatchQueryDTO query);

    MatchVO getMatchDetail(Long matchId);

    List<OddsVO> getOdds(Long matchId);

    BetCreateVO placeBet(Long userId, String clientIp, BetCreateDTO request);

    PageResult<BetOrderVO> listOrders(Long userId, OrderQueryDTO query);

    BetOrderVO getOrderDetail(Long userId, String orderNo);

    ResultCallbackVO handleResultCallback(ResultCallbackDTO request);

    void settleByMatch(Long matchId);
}
