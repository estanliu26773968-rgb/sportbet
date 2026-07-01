package com.sportbet.payment.domain.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDate;

@Data
@Schema(description = "对账记录查询")
public class ReconciliationQueryDTO {

    @Schema(description = "渠道ID")
    private Long channelId;

    @Schema(description = "对账日期")
    private LocalDate reconDate;

    @Schema(description = "页码")
    private Integer pageNum = 1;

    @Schema(description = "每页大小")
    private Integer pageSize = 20;
}
