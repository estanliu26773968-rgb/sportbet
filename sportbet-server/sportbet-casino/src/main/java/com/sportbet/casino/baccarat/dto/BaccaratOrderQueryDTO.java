package com.sportbet.casino.baccarat.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
@Schema(description = "百家乐订单查询")
public class BaccaratOrderQueryDTO {

    @Schema(description = "页码")
    private int pageNum = 1;

    @Schema(description = "每页条数")
    private int pageSize = 20;

    @Schema(description = "订单状态")
    private Integer status;

    @Schema(description = "桌台ID")
    private Long tableId;

    @Schema(description = "局ID")
    private Long roundId;

    @Schema(description = "局号")
    private String roundNo;
}
