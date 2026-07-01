package com.sportbet.wallet.service.impl;

import com.sportbet.common.enums.ResultCodeEnum;
import com.sportbet.common.tenant.TenantContext;
import com.sportbet.common.exception.BizException;
import com.sportbet.wallet.domain.dto.BalanceQueryDTO;
import com.sportbet.wallet.domain.entity.WalletAccount;
import com.sportbet.wallet.domain.enums.AccountType;
import com.sportbet.wallet.domain.vo.BalanceVO;
import com.sportbet.wallet.domain.vo.WalletAccountItemVO;
import com.sportbet.wallet.domain.vo.WalletPortfolioVO;
import com.sportbet.wallet.mapper.WalletAccountMapper;
import com.sportbet.wallet.service.WalletAccountService;
import com.sportbet.wallet.util.AmountUtil;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class WalletAccountServiceImpl implements WalletAccountService {

    private final WalletAccountMapper walletAccountMapper;

    public WalletAccountServiceImpl(WalletAccountMapper walletAccountMapper) {
        this.walletAccountMapper = walletAccountMapper;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public WalletAccount getOrCreateAccount(Long userId, AccountType accountType, String currency, String chainType) {
        WalletAccount account = walletAccountMapper.selectByUserAndType(
                userId, accountType.getCode(), currency, chainType);
        if (account != null) {
            return account;
        }
        WalletAccount newAccount = new WalletAccount();
        newAccount.setTenantId(TenantContext.getTenantId());
        newAccount.setUserId(userId);
        newAccount.setAccountType(accountType.getCode());
        newAccount.setCurrency(currency);
        newAccount.setChainType(chainType);
        newAccount.setAvailableBalance(AmountUtil.zero());
        newAccount.setFrozenBalance(AmountUtil.zero());
        newAccount.setVersion(0);
        newAccount.setStatus(1);
        newAccount.setCreatedAt(LocalDateTime.now());
        newAccount.setUpdatedAt(LocalDateTime.now());
        walletAccountMapper.insert(newAccount);
        return newAccount;
    }

    @Override
    public WalletAccount getAccountForUpdate(Long accountId) {
        WalletAccount account = walletAccountMapper.selectForUpdate(accountId);
        if (account == null) {
            throw new BizException(ResultCodeEnum.ORDER_NOT_FOUND, "钱包账户不存在");
        }
        if (account.getStatus() != null && account.getStatus() == 0) {
            throw new BizException(ResultCodeEnum.ACCOUNT_FROZEN);
        }
        return account;
    }

    @Override
    public WalletAccount getById(Long accountId) {
        WalletAccount account = walletAccountMapper.selectById(accountId);
        if (account == null) {
            throw new BizException(ResultCodeEnum.ORDER_NOT_FOUND, "钱包账户不存在");
        }
        return account;
    }

    @Override
    public BalanceVO queryBalance(BalanceQueryDTO query) {
        WalletAccount account = walletAccountMapper.selectByUserAndType(
                query.getUserId(),
                query.getAccountType().getCode(),
                query.getCurrency(),
                query.getChainType());
        if (account == null) {
            return BalanceVO.builder()
                    .userId(query.getUserId())
                    .accountType(query.getAccountType().getCode())
                    .currency(query.getCurrency())
                    .chainType(query.getChainType())
                    .availableBalance(AmountUtil.zero())
                    .frozenBalance(AmountUtil.zero())
                    .totalBalance(AmountUtil.zero())
                    .build();
        }
        return toBalanceVO(account);
    }

    @Override
    public WalletPortfolioVO queryPortfolio(Long userId) {
        BalanceQueryDTO query = new BalanceQueryDTO();
        query.setUserId(userId);
        BalanceVO center = queryBalance(query);
        BigDecimal total = center.getTotalBalance() == null ? AmountUtil.zero() : center.getTotalBalance();
        List<WalletAccountItemVO> accounts = List.of(
                portfolioItem("CENTER", "中心钱包", total),
                portfolioItem("SPORTS", "体育钱包", AmountUtil.zero()),
                portfolioItem("LOTTERY", "彩票钱包", AmountUtil.zero()),
                portfolioItem("LIVE", "真人钱包", AmountUtil.zero()),
                portfolioItem("SLOT", "电子钱包", AmountUtil.zero())
        );
        return WalletPortfolioVO.builder()
                .totalBalance(total)
                .currency(center.getCurrency() == null ? "CNY" : center.getCurrency())
                .accounts(accounts)
                .build();
    }

    private static WalletAccountItemVO portfolioItem(String code, String name, BigDecimal balance) {
        return WalletAccountItemVO.builder()
                .code(code)
                .name(name)
                .balance(balance)
                .currency("CNY")
                .build();
    }

    public static BalanceVO toBalanceVO(WalletAccount account) {
        return BalanceVO.builder()
                .accountId(account.getId())
                .userId(account.getUserId())
                .accountType(account.getAccountType())
                .currency(account.getCurrency())
                .chainType(account.getChainType())
                .availableBalance(account.getAvailableBalance())
                .frozenBalance(account.getFrozenBalance())
                .totalBalance(AmountUtil.add(account.getAvailableBalance(), account.getFrozenBalance()))
                .build();
    }
}
