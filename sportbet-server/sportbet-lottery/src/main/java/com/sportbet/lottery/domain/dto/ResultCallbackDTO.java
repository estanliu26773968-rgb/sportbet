package com.sportbet.lottery.domain.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
@Schema(description = "第三方开奖回调")
public class ResultCallbackDTO {

    @NotBlank
    @Schema(description = "期号")
    private String issueNo;

    @NotBlank
    @Schema(description = "开奖号码 红球|蓝球")
    private String result;

    @NotBlank
    private String timestamp;

    @NotBlank
    private String sign;
}
