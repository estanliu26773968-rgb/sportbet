package com.sportbet.casino.roulette.domain.vo;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

@Data
@Builder
public class RlSpinResultVO {

    private String orderNo;
    private String status;
    private String settleStatus;
    private Integer spinResult;
    private String color;
    private String parity;
    private String dozen;
    private BigDecimal totalBet;
    private BigDecimal totalPayout;
    private List<RlBetHitVO> betHits;
}
