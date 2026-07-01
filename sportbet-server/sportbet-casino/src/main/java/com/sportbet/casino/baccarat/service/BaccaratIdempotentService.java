package com.sportbet.casino.baccarat.service;

import com.sportbet.casino.baccarat.vo.BaccaratBetCreateVO;

public interface BaccaratIdempotentService {

    BaccaratBetCreateVO getCachedBet(Long userId, String idempotentKey);

    void cacheBet(Long userId, String idempotentKey, BaccaratBetCreateVO result);
}
