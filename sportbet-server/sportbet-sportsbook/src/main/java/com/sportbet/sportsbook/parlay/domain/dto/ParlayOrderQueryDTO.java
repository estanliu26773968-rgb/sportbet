package com.sportbet.sportsbook.parlay.domain.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
@Schema(description = "串关订单查询")
public class ParlayOrderQueryDTO {

    @Schema(description = "订单号")
    private String orderNo;

    @Schema(description = "状态")
    private String status;

    @Schema(description = "页码")
    private int pageNum = 1;

    @Schema(description = "每页条数")
    private int pageSize = 20;
}
