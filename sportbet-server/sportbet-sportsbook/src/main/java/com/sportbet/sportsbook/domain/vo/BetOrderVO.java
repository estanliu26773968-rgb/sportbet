package com.sportbet.sportsbook.domain.vo;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
public class BetOrderVO {

    private String orderNo;
    private String betType;
    private Integer betCount;
    private BigDecimal totalStake;
    private BigDecimal totalOdds;
    private BigDecimal potentialWin;
    private BigDecimal actualWin;
    private Integer status;
    private String statusDesc;
    private String displayStatus;
    private String settleResult;
    private LocalDateTime createdAt;
    private LocalDateTime settledAt;
    private List<BetDetailVO> details;
}
