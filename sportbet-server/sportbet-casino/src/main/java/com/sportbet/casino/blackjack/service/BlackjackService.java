package com.sportbet.casino.blackjack.service;

import com.sportbet.casino.blackjack.domain.dto.BjActionDTO;
import com.sportbet.casino.blackjack.domain.dto.BjStartDTO;
import com.sportbet.casino.blackjack.domain.vo.BjGameStateVO;
import com.sportbet.casino.blackjack.domain.vo.BjSettlementVO;

public interface BlackjackService {

    BjGameStateVO start(Long userId, String clientIp, BjStartDTO request);

    BjGameStateVO action(Long userId, BjActionDTO request);

    BjSettlementVO getResult(Long userId, String orderNo);
}
