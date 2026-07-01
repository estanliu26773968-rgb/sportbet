package com.sportbet.risk.riskcase.domain.dto;

import lombok.Data;

@Data
public class RiskCaseQueryDTO {
    private Long userId;
    private String status;
    private String deviceId;
    private Long matchId;
    private Long marketId;
    private Integer page = 1;
    private Integer pageSize = 20;
}
