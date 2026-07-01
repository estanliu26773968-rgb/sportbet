package com.sportbet.casino.dragontiger.service;

import com.sportbet.casino.dragontiger.domain.dto.DtPlaceDTO;
import com.sportbet.casino.dragontiger.domain.vo.DtDealResultVO;
import com.sportbet.casino.dragontiger.domain.vo.DtHistoryItemVO;

import java.util.List;

public interface DragonTigerService {

    DtDealResultVO place(Long userId, String clientIp, DtPlaceDTO request);

    DtDealResultVO getResult(Long userId, String orderNo);

    List<DtHistoryItemVO> history(Long tableId, int limit);
}
