package com.sportbet.casino.roulette.service;

import com.sportbet.casino.roulette.domain.dto.RlPlaceDTO;
import com.sportbet.casino.roulette.domain.vo.RlSpinResultVO;

public interface RouletteService {

    RlSpinResultVO place(Long userId, String clientIp, RlPlaceDTO request);

    RlSpinResultVO getResult(Long userId, String orderNo);
}
