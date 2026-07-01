package com.sportbet.casino.baccarat.service;

import com.sportbet.casino.baccarat.entity.BaccaratRound;
import com.sportbet.casino.baccarat.entity.BaccaratTable;
import com.sportbet.casino.baccarat.vo.BaccaratRoundVO;

public interface BaccaratRoundService {

    BaccaratRound ensureActiveRound(BaccaratTable table);

    void advanceRoundLifecycle(BaccaratRound round);

    BaccaratRoundVO toRoundVO(BaccaratRound round);

    void settleRound(BaccaratRound round);
}
