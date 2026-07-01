package com.sportbet.casino.blackjack.domain.vo;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class BjGameStateVO {

    private String orderNo;
    private String status;
    private BjHandVO playerHand;
    private BjHandVO dealerHand;
    private String dealerUpCard;
    private boolean canHit;
    private boolean canStand;
    private boolean canDouble;
}
