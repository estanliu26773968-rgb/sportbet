package com.sportbet.risk.limit.domain.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

@Data
public class LimitCheckRequest {
    private Long userId;
    private String currency;
    private BigDecimal stake;
    private Boolean parlay;
    private List<Long> matchIds;
    private List<Long> oddsIds;
    private List<Long> leagueIds;
    private BigDecimal potentialPayout;
}
