package com.sportbet.admin.domain.vo;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
public class AdminWithdrawDetailVO {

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
    private String bankInfo;
    private Integer status;
    private String statusDesc;
    private Long auditUserId;
    private String auditRemark;
    private LocalDateTime auditAt;
    private String channelOrderNo;
    private Long freezeLedgerId;
    private Long debitLedgerId;
    private String failReason;
    private LocalDateTime paidAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
