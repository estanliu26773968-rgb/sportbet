package com.sportbet.payment.domain.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@Builder
@Schema(description = "对账记录")
public class ReconciliationVO {

    private String reconNo;
    private Long channelId;
    private String channelCode;
    private LocalDate reconDate;
    private BigDecimal channelTotalAmount;
    private BigDecimal platformTotalAmount;
    private BigDecimal diffAmount;
    private Integer channelTotalCount;
    private Integer platformTotalCount;
    private Integer diffCount;
    private Integer status;
    private String statusDesc;
    private LocalDateTime createdAt;
}
