package com.sportbet.casino.baccarat.vo;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;

@Data
@Builder
public class BaccaratBetAreaVO {

    private String area;
    private String areaDesc;
    private BigDecimal amount;
    private BigDecimal payout;
}
