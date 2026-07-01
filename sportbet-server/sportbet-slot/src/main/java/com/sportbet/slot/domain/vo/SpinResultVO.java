package com.sportbet.slot.domain.vo;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;

@Data
@Builder
public class SpinResultVO {

    private String spinNo;
    private BigDecimal betAmount;
    private BigDecimal winAmount;
    private Boolean freeSpin;
    private Integer freeSpinRemaining;
    private Integer status;
    private String statusDesc;
    private String displayStatus;
}
