package com.sportbet.casino.domain.vo;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
public class CasinoOrderVO {

    private String orderNo;
    private Long tableId;
    private String tableName;
    private String roundNo;
    private String gameType;
    private BigDecimal totalStake;
    private BigDecimal winAmount;
    private Integer status;
    private String statusDesc;
    private String displayStatus;
    private String settleResult;
    private List<BetAreaVO> betAreas;
    private LocalDateTime createdAt;
    private LocalDateTime settledAt;
}
