package com.sportbet.sportsbook.domain.dto.simulator;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class SimulatorScoreDTO {

    @NotNull
    @Min(0)
    @Schema(description = "主队比分")
    private Integer homeScore;

    @NotNull
    @Min(0)
    @Schema(description = "客队比分")
    private Integer awayScore;
}
