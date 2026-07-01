package com.sportbet.casino.dragontiger.domain.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

@Data
public class DtPlaceDTO {

    @NotNull(message = "桌台ID不能为空")
    private Long tableId;

    @NotEmpty(message = "下注项不能为空")
    @Valid
    private List<DtBetItemDTO> bets;

    private String idempotentKey;
    private Long debugSeed;
}
