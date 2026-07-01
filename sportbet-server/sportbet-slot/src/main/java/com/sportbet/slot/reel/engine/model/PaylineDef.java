package com.sportbet.slot.reel.engine.model;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class PaylineDef {

    private int lineIndex;
    private int[] positions;
}
