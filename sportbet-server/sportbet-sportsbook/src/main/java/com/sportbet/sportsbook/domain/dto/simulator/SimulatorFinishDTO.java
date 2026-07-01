package com.sportbet.sportsbook.domain.dto.simulator;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class SimulatorFinishDTO {

    @NotNull
    @Min(0)
    private Integer homeScore;

    @NotNull
    @Min(0)
    private Integer awayScore;

    @Schema(description = "FINISHED / CANCELLED，默认 FINISHED")
    private String status;
}
