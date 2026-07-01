package com.sportbet.casino.roulette.service;

import com.sportbet.casino.roulette.domain.vo.RlSpinResultVO;

public interface RouletteIdempotentService {

    RlSpinResultVO getCached(Long userId, String idempotentKey);

    void cache(Long userId, String idempotentKey, RlSpinResultVO result);
}
