package com.sportbet.admin.domain.vo;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;

@Data
@Builder
public class AdminFundOverviewVO {

    private Long userId;
    private String username;
    private BigDecimal availableBalance;
    private BigDecimal frozenBalance;
    private BigDecimal totalAssets;
}
