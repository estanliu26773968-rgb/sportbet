package com.sportbet.sportsbook.parlay.domain.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
@Schema(description = "串关购物车添加选项")
public class ParlayAddLegDTO {

    @NotNull
    @Valid
    @Schema(description = "待添加的投注腿")
    private ParlayLegDTO leg;
}
