package com.sportbet.casino.domain.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

@Data
@Schema(description = "真人下注请求")
public class CasinoBetDTO {

    @NotNull
    @Schema(description = "桌台ID")
    private Long tableId;

    @NotNull
    @Schema(description = "会话ID")
    private Long sessionId;

    @NotEmpty
    @Valid
    @Schema(description = "下注区域列表")
    private List<BetAreaDTO> betAreas;

    @Schema(description = "幂等键")
    private String idempotentKey;
}
