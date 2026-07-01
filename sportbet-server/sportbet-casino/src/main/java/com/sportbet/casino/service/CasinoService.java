package com.sportbet.casino.service;

import com.sportbet.common.result.PageResult;
import com.sportbet.casino.domain.dto.CasinoBetDTO;
import com.sportbet.casino.domain.dto.CasinoOrderQueryDTO;
import com.sportbet.casino.domain.dto.ResultCallbackDTO;
import com.sportbet.casino.domain.vo.CasinoBetCreateVO;
import com.sportbet.casino.domain.vo.CasinoOrderVO;
import com.sportbet.casino.domain.vo.CasinoSessionVO;
import com.sportbet.casino.domain.vo.CasinoTableVO;
import com.sportbet.casino.domain.vo.ResultCallbackVO;

import java.util.List;

public interface CasinoService {

    List<CasinoTableVO> listTables();

    CasinoSessionVO getSession(Long userId, Long tableId, String clientIp);

    CasinoBetCreateVO placeBet(Long userId, String clientIp, CasinoBetDTO request);

    PageResult<CasinoOrderVO> listOrders(Long userId, CasinoOrderQueryDTO query);

    CasinoOrderVO getOrderDetail(Long userId, String orderNo);

    ResultCallbackVO handleResultCallback(ResultCallbackDTO request);

    void settleByRound(Long tableId, String roundNo, String gameResult, String callbackId);
}
