package com.sportbet.casino.baccarat.vo;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
public class BaccaratOrderVO {

    private String orderNo;
    private Long tableId;
    private String tableName;
    private Long roundId;
    private String roundNo;
    private BigDecimal totalStake;
    private BigDecimal winAmount;
    private BigDecimal netAmount;
    private Integer status;
    private String statusDesc;
    private String displayStatus;
    private String settleResult;
    private List<BaccaratBetAreaVO> betAreas;
    private LocalDateTime createdAt;
    private LocalDateTime settledAt;
}
