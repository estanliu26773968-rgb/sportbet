package com.sportbet.wallet.domain.vo;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

@Data
@Builder
public class WalletPortfolioVO {

    private BigDecimal totalBalance;
    private String currency;
    private List<WalletAccountItemVO> accounts;
}
