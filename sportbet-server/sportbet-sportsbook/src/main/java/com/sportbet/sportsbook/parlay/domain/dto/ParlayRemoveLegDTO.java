package com.sportbet.sportsbook.parlay.domain.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
@Schema(description = "串关购物车移除选项")
public class ParlayRemoveLegDTO {

    @NotNull
    @Schema(description = "赔率ID")
    private Long oddsId;
}
