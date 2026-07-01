package com.sportbet.sportsbook.parlay.domain.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
@Schema(description = "串关取消请求")
public class ParlayCancelDTO {

    @NotBlank
    @Schema(description = "串关单号，PL 前缀")
    private String orderNo;

    @Schema(description = "取消原因")
    private String reason;
}
