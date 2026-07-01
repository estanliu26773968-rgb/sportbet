package com.sportbet.slot.domain.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
@Schema(description = "Spin历史查询")
public class SpinHistoryQueryDTO {

    private Long gameId;
    private Integer pageNum = 1;
    private Integer pageSize = 20;
}
