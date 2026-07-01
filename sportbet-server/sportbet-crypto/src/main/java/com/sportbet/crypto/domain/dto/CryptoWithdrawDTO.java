package com.sportbet.crypto.domain.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

@Data
@Schema(description = "USDT提现申请")
public class CryptoWithdrawDTO {

    @NotBlank
    @Schema(description = "链类型 TRC20/ERC20/BEP20")
    private String chainType;

    @NotBlank
    @Schema(description = "提现目标地址")
    private String toAddress;

    @NotNull
    @DecimalMin("0.0001")
    @Schema(description = "提现金额")
    private BigDecimal amount;

    @Schema(description = "幂等键")
    private String idempotentKey;
}
