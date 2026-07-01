package com.sportbet.casino.dragontiger.domain.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class DtBetItemDTO {

    @NotBlank(message = "玩法不能为空")
    private String betType;

    @NotNull(message = "下注金额不能为空")
    @DecimalMin(value = "0.01", message = "下注金额必须大于0")
    private BigDecimal amount;
}
