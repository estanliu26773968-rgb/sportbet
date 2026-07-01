package com.sportbet.sportsbook.parlay.domain.dto;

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
@Schema(description = "串关下单请求")
public class ParlayPlaceDTO {

    @NotBlank
    @Schema(description = "PRE_MATCH / LIVE")
    private String betType;

    @NotNull
    @DecimalMin("1.0000")
    @Schema(description = "投注金额")
    private BigDecimal stakeAmount;

    @NotEmpty
    @Valid
    @Schema(description = "串关腿列表，至少2场")
    private List<ParlayLegDTO> legs;

    @NotBlank
    @Schema(description = "幂等键")
    private String idempotentKey;

    @Schema(description = "赔率变化策略：REQUIRE_RECONFIRM / ACCEPT_HIGHER_ODDS / ACCEPT_LOWER_ODDS")
    private String oddsChangePolicy;

    @Schema(description = "设备指纹")
    private String deviceId;
}
