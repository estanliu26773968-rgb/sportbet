package com.sportbet.casino.blackjack.domain.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;

import java.math.BigDecimal;

@Data
@Schema(description = "21点开始游戏请求")
public class BjStartDTO {

    @Schema(description = "桌台ID")
    private Long tableId;

    @NotNull
    @Positive
    @Schema(description = "下注金额")
    private BigDecimal betAmount;

    @Schema(description = "幂等键")
    private String idempotentKey;

    @Schema(description = "调试种子（仅 debug 模式）")
    private Long debugSeed;
}
