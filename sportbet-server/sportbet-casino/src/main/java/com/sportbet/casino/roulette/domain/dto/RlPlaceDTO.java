package com.sportbet.casino.roulette.domain.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.List;

@Data
@Schema(description = "轮盘下注请求")
public class RlPlaceDTO {

    @Schema(description = "桌台ID")
    private Long tableId;

    @Schema(description = "幂等键")
    private String idempotentKey;

    @Schema(description = "调试种子（仅 debug 模式）")
    private Long debugSeed;

    @NotEmpty
    @Valid
    @Schema(description = "下注项列表")
    private List<RlBetItemDTO> bets;
}
