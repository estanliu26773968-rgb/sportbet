package com.sportbet.risk.exposure.domain.vo;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;

@Data
@Builder
public class ExposureReserveResult {
    private String reservationNo;
    private String bizOrderNo;
    private boolean duplicate;
    private BigDecimal totalLiability;
    private String state;
}
