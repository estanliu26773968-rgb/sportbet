package com.sportbet.casino.blackjack.service;

import com.sportbet.casino.blackjack.domain.vo.BjGameStateVO;

public interface BlackjackIdempotentService {

    BjGameStateVO getCachedStart(Long userId, String idempotentKey);

    void cacheStart(Long userId, String idempotentKey, BjGameStateVO result);

    BjGameStateVO getCachedAction(Long userId, String orderNo, String idempotentKey);

    void cacheAction(Long userId, String orderNo, String idempotentKey, BjGameStateVO result);
}
