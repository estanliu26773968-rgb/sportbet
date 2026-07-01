package com.sportbet.lottery.domain.vo;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
public class OrderVO {

    private String orderNo;
    private String lotteryType;
    private String issueNo;
    private String betNumbers;
    private Integer betCount;
    private Integer multiple;
    private BigDecimal amount;
    private Boolean chase;
    private String chaseNo;
    private Integer status;
    private String statusDesc;
    private Integer prizeLevel;
    private BigDecimal prizeAmount;
    private LocalDateTime createdAt;
}
