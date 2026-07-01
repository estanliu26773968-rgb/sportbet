package com.sportbet.admin.domain.vo;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
public class AdminAgentWithdrawVO {

    private String orderNo;
    private Long userId;
    private String agentCode;
    private String agentLevel;
    private String agentLevelDesc;
    private String withdrawType;
    private BigDecimal amount;
    private BigDecimal fee;
    private String currency;
    private String chainType;
    private String toAddress;
    private Integer status;
    private String statusDesc;
    private LocalDateTime createdAt;
}
