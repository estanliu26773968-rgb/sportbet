package com.sportbet.casino.roulette.domain.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;

import java.math.BigDecimal;

@Data
@Schema(description = "轮盘单注项")
public class RlBetItemDTO {

    @NotBlank
    @Schema(description = "下注类型：RED/BLACK/ODD/EVEN/STRAIGHT/DOZEN_1/DOZEN_2/DOZEN_3")
    private String betType;

    @Schema(description = "STRAIGHT 号码 0-36")
    private Integer number;

    @NotNull
    @Positive
    @Schema(description = "下注金额")
    private BigDecimal amount;
}
