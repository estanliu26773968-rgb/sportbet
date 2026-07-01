package com.sportbet.dashboard.domain.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Data
public class DashboardTrendVO {
    private List<String> dates;
    private List<BigDecimal> rechargeTrend;
    private List<BigDecimal> withdrawTrend;
    private List<BigDecimal> ggrTrend;
    private List<Integer> activeUserTrend;
    private List<BigDecimal> betTrend;
    private List<DashboardProductVO> productGgrCompare;
}
