package com.sportbet.lottery.domain.vo;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;

@Data
@Builder
public class BetCreateVO {

    private String orderNo;
    private String issueNo;
    private String lotteryType;
    private Integer betCount;
    private Integer multiple;
    private BigDecimal amount;
    private Integer status;
    private String statusDesc;
}
