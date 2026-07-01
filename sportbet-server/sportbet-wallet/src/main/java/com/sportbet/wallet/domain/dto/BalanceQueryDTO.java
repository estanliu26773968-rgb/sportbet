package com.sportbet.wallet.domain.dto;

import com.sportbet.wallet.domain.enums.AccountType;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class BalanceQueryDTO {

    @NotNull(message = "userId不能为空")
    private Long userId;

    private AccountType accountType = AccountType.FIAT;

    private String currency = "CNY";

    private String chainType;
}
