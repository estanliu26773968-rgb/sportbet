package com.sportbet.slot.reel.domain.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class ReelSpinDTO {

    private String gameCode = "CLASSIC_3X3";

    /** 与 gameCode 等价，兼容 E2E / 前端 gameType 字段 */
    private String gameType;

    @NotNull(message = "下注金额不能为空")
    @DecimalMin(value = "0.01", message = "下注金额至少 0.01")
    private BigDecimal betAmount;

    @NotBlank(message = "幂等键不能为空")
    private String idempotentKey;

    /** debug 模式下可传入固定种子复现转轴 */
    private Long debugSeed;
}
