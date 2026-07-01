package com.sportbet.activity.domain.vo;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Data
@Builder
public class TurnoverVO {

    private LocalDate statDate;
    private BigDecimal todayTurnover;
    private BigDecimal totalTurnover;
    private BigDecimal activityTurnover;
    private List<TurnoverItemVO> items;

    @Data
    @Builder
    public static class TurnoverItemVO {
        private String sourceType;
        private String sourceDesc;
        private BigDecimal dailyAmount;
        private BigDecimal totalAmount;
    }
}
