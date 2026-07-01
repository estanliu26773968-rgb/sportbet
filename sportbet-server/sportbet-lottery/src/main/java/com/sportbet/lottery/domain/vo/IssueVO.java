package com.sportbet.lottery.domain.vo;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Builder
public class IssueVO {

    private String issueNo;
    private String lotteryType;
    private String lotteryTypeDesc;
    private LocalDateTime saleStart;
    private LocalDateTime saleEnd;
    private LocalDateTime drawTime;
    private String drawNumbers;
    private Integer status;
    private String statusDesc;
}
