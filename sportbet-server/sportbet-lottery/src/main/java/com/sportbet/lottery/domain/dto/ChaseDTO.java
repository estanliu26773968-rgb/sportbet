package com.sportbet.lottery.domain.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
@Schema(description = "追号投注请求")
public class ChaseDTO {

    @NotBlank
    @Schema(description = "彩种 SSQ")
    private String lotteryType;

    @NotBlank
    @Schema(description = "起始期号")
    private String issueNo;

    @NotBlank
    @Schema(description = "投注号码")
    private String betNumbers;

    @NotNull
    @Min(1)
    private Integer betCount;

    @NotNull
    @Min(1)
    @Max(99)
    private Integer multiple;

    @NotNull
    @Min(2)
    @Max(50)
    @Schema(description = "追号期数")
    private Integer chasePeriods;

    @Schema(description = "中奖是否停止追号，默认跟随配置")
    private Boolean stopOnWin;

    @Schema(description = "幂等键")
    private String idempotentKey;
}
