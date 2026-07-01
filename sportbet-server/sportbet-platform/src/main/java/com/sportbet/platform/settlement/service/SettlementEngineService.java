package com.sportbet.platform.settlement.service;

import com.sportbet.platform.settlement.domain.vo.SettlementBatchVO;

import java.time.LocalDate;
import java.util.List;

public interface SettlementEngineService {

    SettlementBatchVO runDailySettlement(Long tenantId, String settleType, LocalDate settleDate);

    List<SettlementBatchVO> listBatches(Long tenantId, String settleType);
}
