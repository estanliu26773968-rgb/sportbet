package com.sportbet.lottery.domain.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
@Schema(description = "彩票订单查询")
public class OrderQueryDTO {

    @Schema(description = "彩种")
    private String lotteryType;

    @Schema(description = "期号")
    private String issueNo;

    @Schema(description = "订单状态")
    private Integer status;

    @Schema(description = "页码", example = "1")
    private Integer pageNum = 1;

    @Schema(description = "每页条数", example = "20")
    private Integer pageSize = 20;
}
