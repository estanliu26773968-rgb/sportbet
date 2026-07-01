package com.sportbet.risk.exposure.domain.dto;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

@Data
@Builder
public class ExposureCheckRequest {
    private Long tenantId;
    private Long userId;
    private String currency;
    private String bizType;
    private String bizOrderNo;
    private String idempotentKey;
    private BigDecimal stakeAmount;
    private BigDecimal totalOdds;
    /** stake * (totalOdds - 1) for parlay/single. */
    private BigDecimal totalLiability;
    private List<ExposureLegDTO> legs;
}
