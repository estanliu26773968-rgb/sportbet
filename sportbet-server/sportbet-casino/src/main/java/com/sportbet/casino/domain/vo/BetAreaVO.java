package com.sportbet.casino.domain.vo;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;

@Data
@Builder
public class BetAreaVO {

    private String area;
    private String areaDesc;
    private BigDecimal amount;
}
