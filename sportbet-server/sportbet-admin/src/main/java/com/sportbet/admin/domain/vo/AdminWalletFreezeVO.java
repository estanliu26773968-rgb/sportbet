package com.sportbet.admin.domain.vo;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
public class AdminWalletFreezeVO {

    private String freezeNo;
    private Long userId;
    private Long accountId;
    private String bizType;
    private String bizOrderNo;
    private BigDecimal amount;
    private Integer status;
    private String statusDesc;
    private Long ledgerId;
    private Long unfreezeLedgerId;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
