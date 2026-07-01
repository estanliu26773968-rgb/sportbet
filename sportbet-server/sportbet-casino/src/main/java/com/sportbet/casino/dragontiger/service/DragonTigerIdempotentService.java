package com.sportbet.casino.dragontiger.service;

import com.sportbet.casino.dragontiger.domain.vo.DtDealResultVO;

public interface DragonTigerIdempotentService {

    DtDealResultVO getCached(Long userId, String idempotentKey);

    void cache(Long userId, String idempotentKey, DtDealResultVO result);
}
