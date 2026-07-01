package com.sportbet.risk.domain.dto;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class RiskEvaluateDTO {
    private Long userId;
    private String username;
    private String bizType;
    private String bizOrderNo;
    private BigDecimal amount;
    private String clientIp;
    private String deviceId;
    private Long matchId;
    private Long marketId;
}
