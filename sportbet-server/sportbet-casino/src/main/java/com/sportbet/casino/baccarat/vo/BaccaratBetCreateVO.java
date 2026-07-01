package com.sportbet.casino.baccarat.vo;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

@Data
@Builder
public class BaccaratBetCreateVO {

    private String orderNo;
    private String roundNo;
    private Long roundId;
    private BigDecimal totalStake;
    private List<BaccaratBetAreaVO> betAreas;
    private Integer status;
    private String statusDesc;
}
