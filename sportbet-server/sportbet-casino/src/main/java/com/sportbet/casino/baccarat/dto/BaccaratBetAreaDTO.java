package com.sportbet.casino.baccarat.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

@Data
@Schema(description = "百家乐下注区域")
public class BaccaratBetAreaDTO {

    @NotBlank
    @Schema(description = "下注区域 BANKER/PLAYER/TIE/...")
    private String area;

    @NotNull
    @Schema(description = "下注金额")
    private BigDecimal amount;
}
