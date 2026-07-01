package com.sportbet.wallet.service;

import com.sportbet.common.result.PageResult;
import com.sportbet.wallet.domain.dto.LedgerQueryDTO;
import com.sportbet.wallet.domain.vo.LedgerHistoryVO;
import com.sportbet.wallet.domain.vo.LedgerVO;

public interface WalletLedgerQueryService {

    PageResult<LedgerVO> queryLedgers(LedgerQueryDTO query);

    PageResult<LedgerHistoryVO> queryLedgerHistory(Long userId, Integer page, Integer size);

    LedgerVO getLedgerDetail(String ledgerNo);
}
