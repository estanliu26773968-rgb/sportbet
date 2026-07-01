package com.sportbet.casino.domain.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
@Schema(description = "真人订单查询")
public class CasinoOrderQueryDTO {

    private Integer status;
    private Long tableId;
    private Integer pageNum = 1;
    private Integer pageSize = 20;
}
