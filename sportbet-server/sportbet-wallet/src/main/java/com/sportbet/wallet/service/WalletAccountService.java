package com.sportbet.wallet.service;

import com.sportbet.wallet.domain.dto.BalanceQueryDTO;
import com.sportbet.wallet.domain.entity.WalletAccount;
import com.sportbet.wallet.domain.enums.AccountType;
import com.sportbet.wallet.domain.vo.BalanceVO;
import com.sportbet.wallet.domain.vo.WalletPortfolioVO;

public interface WalletAccountService {

    WalletAccount getOrCreateAccount(Long userId, AccountType accountType, String currency, String chainType);

    WalletAccount getAccountForUpdate(Long accountId);

    WalletAccount getById(Long accountId);

    BalanceVO queryBalance(BalanceQueryDTO query);

    WalletPortfolioVO queryPortfolio(Long userId);
}
