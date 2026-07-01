package com.sportbet.payment.domain.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

@Data
@Schema(description = "APP提现请求")
public class WithdrawCreateDTO {

    @NotNull(message = "提现金额不能为空")
    @DecimalMin(value = "0.0001", message = "提现金额必须大于0")
    @Schema(description = "提现金额", example = "500")
    private BigDecimal amount;
}
