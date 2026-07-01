package com.sportbet.payment.domain.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

@Data
@Schema(description = "APP充值请求")
public class DepositCreateDTO {

    @NotNull(message = "充值金额不能为空")
    @DecimalMin(value = "0.0001", message = "充值金额必须大于0")
    @Schema(description = "充值金额", example = "1000")
    private BigDecimal amount;

    @NotBlank(message = "币种不能为空")
    @Schema(description = "币种", example = "CNY")
    private String currency;

    @NotBlank(message = "支付渠道不能为空")
    @Schema(description = "支付渠道", example = "BANK")
    private String channel;
}
