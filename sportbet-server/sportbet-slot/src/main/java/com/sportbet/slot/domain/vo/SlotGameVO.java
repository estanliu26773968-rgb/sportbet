package com.sportbet.slot.domain.vo;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;

@Data
@Builder
public class SlotGameVO {

    private Long gameId;
    private String gameCode;
    private String gameName;
    private String gameType;
    private String providerCode;
    private BigDecimal rtp;
    private BigDecimal minBet;
    private BigDecimal maxBet;
    private Boolean hasJackpot;
    private Boolean hasFreeSpin;
    private BigDecimal jackpotPool;
    private String thumbnailUrl;
}
