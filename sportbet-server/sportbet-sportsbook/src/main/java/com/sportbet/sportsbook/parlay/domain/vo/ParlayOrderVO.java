package com.sportbet.sportsbook.parlay.domain.vo;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
public class ParlayOrderVO {

    private Long orderId;
    private String orderNo;
    private String betType;
    private Integer betCount;
    private BigDecimal stakeAmount;
    private BigDecimal totalOdds;
    private BigDecimal potentialWin;
    private BigDecimal actualWin;
    private String status;
    private String statusDesc;
    private String settleStatus;
    private String settleStatusDesc;
    private LocalDateTime createdAt;
    private LocalDateTime settledAt;
    private List<ParlayItemVO> items;
}
