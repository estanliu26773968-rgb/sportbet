package com.sportbet.casino.domain.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

@Data
@Schema(description = "下注区域")
public class BetAreaDTO {

    @NotBlank
    @Schema(description = "BANKER/PLAYER/TIE")
    private String area;

    @NotNull
    @DecimalMin("0.0001")
    @Schema(description = "下注金额")
    private BigDecimal amount;
}
