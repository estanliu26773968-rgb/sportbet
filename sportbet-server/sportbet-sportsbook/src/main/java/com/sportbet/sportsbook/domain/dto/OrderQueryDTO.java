package com.sportbet.sportsbook.domain.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
@Schema(description = "订单列表查询")
public class OrderQueryDTO {

    @Schema(description = "订单状态")
    private Integer status;

    @Schema(description = "投注类型 PRE_MATCH/LIVE")
    private String betType;

    private Integer pageNum = 1;

    private Integer pageSize = 20;
}
