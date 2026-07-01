package com.sportbet.casino.roulette.engine.model;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class SpinOutcome {

    private int number;
    private String color;
    private String parity;
    private String dozen;
}
