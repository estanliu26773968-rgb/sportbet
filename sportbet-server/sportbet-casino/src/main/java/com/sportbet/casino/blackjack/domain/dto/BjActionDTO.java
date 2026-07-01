package com.sportbet.casino.blackjack.domain.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
@Schema(description = "21点玩家操作请求")
public class BjActionDTO {

    @NotBlank
    @Schema(description = "订单号 BJ*")
    private String orderNo;

    @NotBlank
    @Schema(description = "操作：HIT/STAND/DOUBLE")
    private String action;

    @Schema(description = "幂等键")
    private String idempotentKey;
}
