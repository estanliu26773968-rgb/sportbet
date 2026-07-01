package com.sportbet.sportsbook.domain.dto.simulator;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class SimulatorOddsDTO {

    @NotNull
    @Schema(description = "赔率 ID")
    private Long oddsId;

    @NotNull
    @DecimalMin("1.01")
    @Schema(description = "新赔率")
    private BigDecimal odds;

    @Schema(description = "0=OPEN 1=SUSPENDED 2=CLOSED，默认 OPEN")
    private Integer status;
}
