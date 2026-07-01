package com.sportbet.casino.domain.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
@Schema(description = "开奖结果回调")
public class ResultCallbackDTO {

    @NotNull
    private Long tableId;

    @NotBlank
    @Schema(description = "局号/会话局号")
    private String sessionNo;

    @NotBlank
    @Schema(description = "BANKER/PLAYER/TIE")
    private String result;

    @NotBlank
    private String timestamp;

    @NotBlank
    private String sign;
}
