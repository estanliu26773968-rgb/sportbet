package com.sportbet.admin.domain.vo;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
public class AdminWithdrawVO {

    private String orderNo;
    private Long userId;
    private Long channelId;
    private String withdrawType;
    private BigDecimal amount;
    private BigDecimal fee;
    private BigDecimal actualAmount;
    private String currency;
    private String chainType;
    private String toAddress;
    private String txHash;
    private Integer status;
    private String statusDesc;
    private String auditRemark;
    private LocalDateTime auditAt;
    private LocalDateTime paidAt;
    private LocalDateTime createdAt;
}
