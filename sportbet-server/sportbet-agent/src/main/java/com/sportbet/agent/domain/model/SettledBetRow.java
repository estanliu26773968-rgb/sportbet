package com.sportbet.agent.domain.model;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class SettledBetRow {

    private String orderNo;
    private Long userId;
    private BigDecimal totalStake;
    private BigDecimal actualWin;
}
