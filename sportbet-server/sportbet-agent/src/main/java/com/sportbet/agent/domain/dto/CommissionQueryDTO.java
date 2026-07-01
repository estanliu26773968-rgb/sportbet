package com.sportbet.agent.domain.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
@Schema(description = "佣金记录查询")
public class CommissionQueryDTO {

    @Schema(description = "结算周期 yyyy-MM-dd")
    private String settlePeriod;

    @Schema(description = "状态 0待结算 1已结算")
    private Integer status;

    private Integer pageNum = 1;

    private Integer pageSize = 20;
}
