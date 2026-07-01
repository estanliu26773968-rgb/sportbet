package com.sportbet.wallet.domain.vo;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;

@Data
@Builder
public class WalletAccountItemVO {

    private String code;
    private String name;
    private BigDecimal balance;
    private String currency;
}
