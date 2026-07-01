package com.sportbet.casino.roulette.engine.model;

import com.sportbet.casino.roulette.domain.enums.RlBetType;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;

@Data
@Builder
public class RlBetLine {

    private RlBetType betType;
    private Integer betNumber;
    private BigDecimal amount;
}
