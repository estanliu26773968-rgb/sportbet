package com.sportbet.casino.dragontiger.domain.vo;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Builder
public class DtHistoryItemVO {

    private String orderNo;
    private Long tableId;
    private String winner;
    private String dragonCard;
    private String tigerCard;
    private Integer dragonRank;
    private Integer tigerRank;
    private LocalDateTime createdAt;
}
