package com.sportbet.wallet.service;

import com.sportbet.wallet.domain.dto.LedgerCommand;
import com.sportbet.wallet.domain.vo.LedgerResult;

/**
 * 统一资金变更入口。所有业务模块禁止直接修改 wallet_account 余额。
 */
public interface LedgerService {

    LedgerResult recharge(LedgerCommand command);

    LedgerResult withdraw(LedgerCommand command);

    LedgerResult freeze(LedgerCommand command);

    LedgerResult unfreeze(LedgerCommand command);

    LedgerResult settle(LedgerCommand command);

    LedgerResult refund(LedgerCommand command);
}
