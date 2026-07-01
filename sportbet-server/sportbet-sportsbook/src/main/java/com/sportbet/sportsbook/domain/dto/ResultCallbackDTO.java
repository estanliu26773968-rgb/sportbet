package com.sportbet.sportsbook.domain.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
@Schema(description = "赛果同步回调")
public class ResultCallbackDTO {

    @NotNull
    @Schema(description = "赛事ID")
    private Long matchId;

    @NotNull
    private Integer homeScore;

    @NotNull
    private Integer awayScore;

    @NotBlank
    @Schema(description = "FINISHED / CANCELLED")
    private String status;

    @NotBlank
    private String timestamp;

    @NotBlank
    private String sign;
}
