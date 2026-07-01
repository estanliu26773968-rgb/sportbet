package com.sportbet.slot.domain.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

@Data
@Schema(description = "第三方开奖回调")
public class ResultCallbackDTO {

    @NotNull
    private Long sessionId;

    @NotBlank
    @Schema(description = "Spin单号")
    private String spinId;

    @NotBlank
    @Schema(description = "NORMAL/FREE_SPIN/JACKPOT")
    private String result;

    @NotNull
    private BigDecimal winAmount;

    @Schema(description = "奖池类型 MINI/MINOR/MAJOR/GRAND")
    private String jackpotType;

    @Schema(description = "奖池金额")
    private BigDecimal jackpotAmount;

    @Schema(description = "奖励免费旋转次数")
    private Integer freeSpinsAwarded;

    @NotBlank
    private String timestamp;

    @NotBlank
    private String sign;
}
