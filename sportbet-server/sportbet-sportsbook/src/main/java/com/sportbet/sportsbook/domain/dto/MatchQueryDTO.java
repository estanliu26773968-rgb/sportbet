package com.sportbet.sportsbook.domain.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
@Schema(description = "赛事列表查询")
public class MatchQueryDTO {

    @Schema(description = "体育类型 FOOTBALL/BASKETBALL")
    private String sportType;

    @Schema(description = "赛事状态 NOT_STARTED/LIVE/FINISHED")
    private String matchStatus;

    @Schema(description = "联赛名称")
    private String leagueName;

    private Integer pageNum = 1;

    private Integer pageSize = 20;
}
