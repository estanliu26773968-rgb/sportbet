package com.sportbet.casino.blackjack.domain.vo;

import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
@Builder
public class BjHandVO {

    private List<String> cards;
    private int handValue;
    private boolean blackjack;
    private boolean bust;
    private boolean stood;
    private boolean doubled;
}
