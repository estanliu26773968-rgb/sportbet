package com.sportbet.lottery.domain.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
@Schema(description = "双色球投注请求")
public class BetDTO {

    @NotBlank
    @Schema(description = "彩种 SSQ", example = "SSQ")
    private String lotteryType;

    @NotBlank
    @Schema(description = "期号", example = "2026001")
    private String issueNo;

    @NotBlank
    @Schema(description = "投注号码 红球逗号分隔|蓝球", example = "01,05,12,18,25,33|08")
    private String betNumbers;

    @NotNull
    @Min(1)
    @Schema(description = "注数", example = "1")
    private Integer betCount;

    @NotNull
    @Min(1)
    @Max(99)
    @Schema(description = "倍数", example = "1")
    private Integer multiple;

    @Schema(description = "投注模式 1单式 2复式", example = "1")
    private Integer betMode;

    @Schema(description = "幂等键")
    private String idempotentKey;
}
