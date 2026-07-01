package com.sportbet.slot.domain.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

@Data
@Schema(description = "Spin请求")
public class SpinDTO {

    @NotNull
    @Schema(description = "会话ID")
    private Long sessionId;

    @DecimalMin("0.0000")
    @Schema(description = "下注金额，免费旋转传0")
    private BigDecimal betAmount;

    @Schema(description = "幂等键")
    private String idempotentKey;
}
