package com.sportbet.admin.domain.vo;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@Builder
public class AdminCheckInRecordVO {

    private Long id;
    private Long userId;
    private LocalDate checkInDate;
    private Integer streakDay;
    private BigDecimal rewardAmount;
    private Long rewardRecordId;
    private LocalDateTime createdAt;
}
