package com.sportbet.risk.riskcase.domain.dto;

import lombok.Data;

import java.util.List;

@Data
public class RiskCaseCreateDTO {
    private Long userId;
    private String username;
    private String bizType;
    private String bizOrderNo;
    private Integer riskScore;
    private String decision;
    private List<String> hitRules;
    private String clientIp;
    private String deviceId;
    private Long matchId;
    private Long marketId;
}
