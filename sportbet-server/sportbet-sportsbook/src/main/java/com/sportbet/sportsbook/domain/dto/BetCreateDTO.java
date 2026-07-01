package com.sportbet.sportsbook.domain.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

@Data
@Schema(description = "下注请求")
public class BetCreateDTO {

    @NotBlank
    @Schema(description = "PRE_MATCH / LIVE")
    private String betType;

    @NotNull
    @DecimalMin("1.0000")
    @Schema(description = "投注金额")
    private BigDecimal totalStake;

    @NotEmpty
    @Valid
    @Schema(description = "投注选项列表")
    private List<BetSelectionDTO> selections;

    @Schema(description = "幂等键")
    private String idempotentKey;

    @Schema(description = "设备指纹")
    private String deviceId;
}
