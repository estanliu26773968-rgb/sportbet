package com.sportbet.wallet.domain.dto;

import com.sportbet.wallet.domain.enums.AccountType;
import com.sportbet.wallet.domain.enums.LedgerBizType;
import com.sportbet.wallet.domain.enums.SettleType;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class LedgerCommand {

    @NotBlank(message = "idempotentKey不能为空")
    private String idempotentKey;

    @NotNull(message = "userId不能为空")
    private Long userId;

    private Long accountId;

    private AccountType accountType = AccountType.FIAT;

    private String currency = "CNY";

    private String chainType;

    @NotNull(message = "bizType不能为空")
    private LedgerBizType bizType;

    @NotBlank(message = "bizOrderNo不能为空")
    private String bizOrderNo;

    @NotNull(message = "amount不能为空")
    @DecimalMin(value = "0.0001", message = "amount必须大于0")
    private BigDecimal amount;

    /** 结算派彩金额（settle WIN 时使用） */
    private BigDecimal winAmount;

    private SettleType settleType;

    private String remark;

    private Long operatorId;
}
