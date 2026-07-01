package com.sportbet.crypto.domain.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;

import java.math.BigDecimal;

@Data
@Schema(description = "开发环境模拟 USDT 充值")
public class CryptoMockRechargeDTO {

    @NotBlank
    @Schema(description = "链类型", example = "TRC20")
    private String chainType;

    @NotNull
    @Positive
    @Schema(description = "充值金额", example = "100")
    private BigDecimal amount;

    @NotBlank
    @Schema(description = "模拟链上交易哈希，需幂等", example = "MOCK_TX_1718000000")
    private String txHash;
}
