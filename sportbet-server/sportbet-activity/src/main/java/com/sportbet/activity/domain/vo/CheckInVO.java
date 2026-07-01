package com.sportbet.activity.domain.vo;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;

@Data
@Builder
public class CheckInVO {

    private Integer streakDay;
    private BigDecimal rewardAmount;
    private String rewardNo;
    private String message;
}
