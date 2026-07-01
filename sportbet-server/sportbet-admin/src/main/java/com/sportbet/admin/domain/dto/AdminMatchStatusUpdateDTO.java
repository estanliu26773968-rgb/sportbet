package com.sportbet.admin.domain.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class AdminMatchStatusUpdateDTO {

    @NotNull(message = "赛事ID不能为空")
    private Long matchId;

    @NotNull(message = "赛事状态不能为空")
    private String matchStatus;

    private Integer betStatus;

    private Integer homeScore;

    private Integer awayScore;
}
