package com.sportbet.activity.domain.dto;

import lombok.Data;

@Data
public class RewardQueryDTO {

    private Integer pageNum = 1;
    private Integer pageSize = 20;
    private String activityCode;
}
