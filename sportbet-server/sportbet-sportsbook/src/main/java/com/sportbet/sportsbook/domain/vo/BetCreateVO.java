package com.sportbet.sportsbook.domain.vo;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;

@Data
@Builder
public class BetCreateVO {

    private String orderNo;
    private String betType;
    private BigDecimal totalStake;
    private BigDecimal totalOdds;
    private BigDecimal potentialWin;
    private Integer status;
    private String statusDesc;
}
