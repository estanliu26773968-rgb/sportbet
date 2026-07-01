package com.sportbet.casino.baccarat.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

@Data
@Schema(description = "百家乐下注请求")
public class BaccaratBetDTO {

    @NotNull
    @Schema(description = "桌台ID")
    private Long tableId;

    @NotEmpty
    @Valid
    @Schema(description = "下注区域列表")
    private List<BaccaratBetAreaDTO> betAreas;

    @Schema(description = "幂等键")
    private String idempotentKey;
}
