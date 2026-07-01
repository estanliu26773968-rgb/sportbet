package com.sportbet.casino.dragontiger.domain.vo;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

@Data
@Builder
public class DtDealResultVO {

    private String orderNo;
    private Long tableId;
    private String winner;
    private String dragonCard;
    private String tigerCard;
    private Integer dragonRank;
    private Integer tigerRank;
    private BigDecimal totalBet;
    private BigDecimal totalPayout;
    private String settleStatus;
    private Long debugSeed;
    private List<DtBetHitVO> betHits;
}
