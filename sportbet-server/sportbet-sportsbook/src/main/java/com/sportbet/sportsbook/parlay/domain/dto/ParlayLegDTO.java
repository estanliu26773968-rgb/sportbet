package com.sportbet.sportsbook.parlay.domain.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

@Data
@Schema(description = "串关单腿选项")
public class ParlayLegDTO {

    @NotNull
    @Schema(description = "赔率ID")
    private Long oddsId;

    @NotNull
    @DecimalMin("1.01")
    @Schema(description = "客户端提交的赔率")
    private BigDecimal oddsValue;

    @NotNull
    @Schema(description = "客户端提交的赔率版本")
    private Integer oddsVersion;
}
