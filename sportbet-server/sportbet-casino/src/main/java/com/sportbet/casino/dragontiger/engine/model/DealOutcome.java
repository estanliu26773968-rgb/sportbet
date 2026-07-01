package com.sportbet.casino.dragontiger.engine.model;

import com.sportbet.casino.dragontiger.domain.enums.DtWinner;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class DealOutcome {

    private String dragonCard;
    private String tigerCard;
    private int dragonRank;
    private int tigerRank;
    private boolean dragonRed;
    private boolean tigerRed;
    private DtWinner winner;
}
