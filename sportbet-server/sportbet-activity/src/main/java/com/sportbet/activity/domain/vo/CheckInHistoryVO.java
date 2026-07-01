package com.sportbet.activity.domain.vo;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
@Builder
public class CheckInHistoryVO {

    private LocalDate checkInDate;
    private Integer streakDay;
    private BigDecimal rewardAmount;
}
