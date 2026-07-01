package com.sportbet.activity.domain.vo;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;

@Data
@Builder
public class WithdrawCheckVO {

    private Boolean allowWithdraw;
    private BigDecimal remainTurnover;
    private BigDecimal lockedBonus;
    private String reason;
}
