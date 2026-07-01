package com.sportbet.casino.dragontiger.engine.model;

import com.sportbet.casino.dragontiger.domain.enums.DtBetType;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;

@Data
@Builder
public class DtBetLine {

    private DtBetType betType;
    private BigDecimal amount;
}
