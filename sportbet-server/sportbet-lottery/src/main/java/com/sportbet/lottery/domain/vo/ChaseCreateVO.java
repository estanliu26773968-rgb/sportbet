package com.sportbet.lottery.domain.vo;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;

@Data
@Builder
public class ChaseCreateVO {

    private String chaseNo;
    private String firstOrderNo;
    private String issueNo;
    private Integer totalPeriods;
    private Integer remainingPeriods;
    private BigDecimal amountPerPeriod;
    private Boolean stopOnWin;
    private Integer status;
    private String statusDesc;
}
