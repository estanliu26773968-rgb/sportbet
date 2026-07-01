package com.sportbet.slot.domain.vo;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
public class SpinDetailVO {

    private String spinNo;
    private Long gameId;
    private String gameName;
    private BigDecimal betAmount;
    private BigDecimal winAmount;
    private Boolean freeSpin;
    private Integer freeSpinRemaining;
    private String resultSymbols;
    private Integer status;
    private String statusDesc;
    private String displayStatus;
    private String jackpotType;
    private BigDecimal jackpotAmount;
    private LocalDateTime createdAt;
}
