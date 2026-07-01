package com.sportbet.casino.roulette.domain.vo;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
public class RlOrderVO {

    private String orderNo;
    private String status;
    private String settleStatus;
    private Integer spinResult;
    private BigDecimal totalBet;
    private BigDecimal totalPayout;
    private List<RlBetHitVO> betHits;
    private LocalDateTime createdAt;
    private LocalDateTime settledAt;
}
